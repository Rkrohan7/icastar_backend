package com.icastar.platform.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.icastar.platform.dto.WorkshopDtos;
import com.icastar.platform.entity.Workshop;
import com.icastar.platform.entity.WorkshopRegistration;
import com.icastar.platform.repository.WorkshopRegistrationRepository;
import com.icastar.platform.repository.WorkshopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkshopService {

    private static final BigDecimal DEFAULT_FEE = new BigDecimal("1499.00");
    private static final String PAYMENT_LINKS_URL = "https://api.razorpay.com/v1/payment_links";
    private final WorkshopRepository workshopRepository;
    private final WorkshopRegistrationRepository registrationRepository;
    private final SystemSettingService systemSettingService;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${icastar.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${icastar.razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Value("${icastar.razorpay.webhook-secret:}")
    private String razorpayWebhookSecret;

    @Transactional(readOnly = true)
    public List<WorkshopDtos.WorkshopResponse> getAllWorkshops() {
        return workshopRepository.findAll().stream().map(this::toWorkshopResponse).toList();
    }

    @Transactional(readOnly = true)
    public WorkshopDtos.WorkshopResponse getWorkshop(Long id) {
        return toWorkshopResponse(findWorkshop(id));
    }

    @Transactional(readOnly = true)
    public WorkshopDtos.PublicWorkshopResponse getPublicWorkshops() {
        boolean enabled = systemSettingService.getBooleanValueOrDefault("workshopsEnabled", true);
        boolean paymentsEnabled = systemSettingService.getBooleanValueOrDefault("workshopPaymentsEnabled", false);
        List<WorkshopDtos.WorkshopResponse> items = enabled
                ? workshopRepository.findByPublishedTrueOrderByCreatedAtDesc().stream()
                .filter(Workshop::isShowOnLanding).map(this::toWorkshopResponse).toList()
                : List.of();
        return new WorkshopDtos.PublicWorkshopResponse(enabled, paymentsEnabled, items);
    }

    @Transactional
    public WorkshopDtos.WorkshopResponse createWorkshop(WorkshopDtos.WorkshopRequest request) {
        Workshop workshop = new Workshop();
        copyRequest(request, workshop, true);
        return toWorkshopResponse(workshopRepository.save(workshop));
    }

    @Transactional
    public WorkshopDtos.WorkshopResponse updateWorkshop(Long id, WorkshopDtos.WorkshopRequest request) {
        Workshop workshop = findWorkshop(id);
        copyRequest(request, workshop, false);
        return toWorkshopResponse(workshopRepository.save(workshop));
    }

    @Transactional
    public WorkshopDtos.WorkshopResponse setPublished(Long id, boolean published) {
        Workshop workshop = findWorkshop(id);
        workshop.setPublished(published);
        return toWorkshopResponse(workshopRepository.save(workshop));
    }

    @Transactional
    public void deleteWorkshop(Long id) {
        Workshop workshop = findWorkshop(id);
        if (registrationRepository.existsByWorkshopId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A workshop with registrations cannot be deleted");
        }
        workshopRepository.delete(workshop);
    }

    @Transactional(readOnly = true)
    public List<WorkshopDtos.AttendeeResponse> getRegistrations(Long workshopId) {
        findWorkshop(workshopId);
        return registrationRepository.findByWorkshopIdOrderByCreatedAtDesc(workshopId)
                .stream().map(this::toAttendeeResponse).toList();
    }

    @Transactional
    public WorkshopDtos.RegistrationResponse register(Long workshopId, WorkshopDtos.RegistrationRequest request) {
        Workshop workshop = workshopRepository.findByIdForUpdate(workshopId)
                .filter(Workshop::isPublished)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workshop not found"));
        if (!systemSettingService.getBooleanValueOrDefault("workshopsEnabled", true)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workshop registrations are unavailable");
        }
        LocalDateTime now = LocalDateTime.now();
        if (workshop.getRegistrationDeadline() != null && now.isAfter(workshop.getRegistrationDeadline())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workshop registration deadline has passed");
        }
        if (workshop.getCapacity() != null
                && registrationRepository.countByWorkshopId(workshopId) >= workshop.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workshop capacity has been reached");
        }

        WorkshopRegistration registration = new WorkshopRegistration();
        registration.setWorkshop(workshop);
        registration.setFullName(request.fullName().trim());
        registration.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        registration.setMobile(request.mobile().trim());
        registration.setAmount(workshop.getFeeAmount() == null ? DEFAULT_FEE : workshop.getFeeAmount());
        registration.setPaymentReference("WS-" + UUID.randomUUID());

        boolean paymentsEnabled = systemSettingService.getBooleanValueOrDefault("workshopPaymentsEnabled", false);
        if (!paymentsEnabled) {
            registration.setPaymentStatus(WorkshopRegistration.PaymentStatus.NOT_REQUIRED);
            return new WorkshopDtos.RegistrationResponse(
                    registrationRepository.save(registration).getId(), false, null);
        }
        if (registration.getAmount().signum() > 0) {
            PaymentLink paymentLink = createPaymentLink(registration);
            registration.setGatewayPaymentLinkId(paymentLink.id());
            registration.setCheckoutUrl(paymentLink.checkoutUrl());
            registration.setPaymentStatus(WorkshopRegistration.PaymentStatus.PENDING);
        } else {
            registration.setPaymentStatus(WorkshopRegistration.PaymentStatus.NOT_REQUIRED);
        }
        WorkshopRegistration saved = registrationRepository.save(registration);
        return new WorkshopDtos.RegistrationResponse(saved.getId(),
                saved.getPaymentStatus() == WorkshopRegistration.PaymentStatus.PENDING,
                saved.getCheckoutUrl());
    }

    @Transactional
    public void processPaymentWebhook(String rawBody, String signature) {
        verifyWebhookSignature(rawBody, signature);
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String event = root.path("event").asText();
            JsonNode paymentLink = root.path("payload").path("payment_link").path("entity");
            String paymentLinkId = paymentLink.path("id").asText(null);
            String reference = paymentLink.path("reference_id").asText(null);
            String status = paymentLink.path("status").asText();
            Optional<WorkshopRegistration> match = paymentLinkId == null
                    ? Optional.empty() : registrationRepository.findByGatewayPaymentLinkId(paymentLinkId);
            if (match.isEmpty() && reference != null) {
                match = registrationRepository.findByPaymentReference(reference);
            }
            if (match.isEmpty()) {
                log.warn("Ignoring verified Razorpay webhook for unknown workshop payment link {}", paymentLinkId);
                return;
            }

            WorkshopRegistration registration = match.get();
            if ("payment_link.paid".equals(event) || "paid".equalsIgnoreCase(status)) {
                if (registration.getPaymentStatus() == WorkshopRegistration.PaymentStatus.PAID) {
                    return;
                }
                registration.setPaymentStatus(WorkshopRegistration.PaymentStatus.PAID);
                registration.setPaidAt(LocalDateTime.now());
                JsonNode payment = root.path("payload").path("payment").path("entity");
                registration.setGatewayPaymentId(payment.path("id").asText(null));
            } else if ("payment_link.cancelled".equals(event) || "payment_link.expired".equals(event)
                    || "cancelled".equalsIgnoreCase(status) || "expired".equalsIgnoreCase(status)) {
                if (registration.getPaymentStatus() != WorkshopRegistration.PaymentStatus.PENDING) {
                    return;
                }
                registration.setPaymentStatus(WorkshopRegistration.PaymentStatus.FAILED);
            } else {
                return;
            }
            registrationRepository.save(registration);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook payload", e);
        }
    }

    private PaymentLink createPaymentLink(WorkshopRegistration registration) {
        if (razorpayKeyId.isBlank() || razorpayKeySecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Workshop payments are enabled but the payment gateway is not configured");
        }
        Map<String, Object> customer = Map.of(
                "name", registration.getFullName(),
                "email", registration.getEmail(),
                "contact", registration.getMobile());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("amount", registration.getAmount().movePointRight(2).longValueExact());
        payload.put("currency", "INR");
        payload.put("accept_partial", false);
        payload.put("reference_id", registration.getPaymentReference());
        payload.put("description", "Workshop registration: " + registration.getWorkshop().getTitle());
        payload.put("customer", customer);
        payload.put("notify", Map.of("sms", false, "email", false));
        payload.put("reminder_enable", false);
        payload.put("expire_by", java.time.Instant.now().plusSeconds(30L * 24 * 60 * 60).getEpochSecond());

        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(razorpayKeyId, razorpayKeySecret);
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    PAYMENT_LINKS_URL, HttpMethod.POST, new HttpEntity<>(payload, headers), JsonNode.class);
            JsonNode body = response.getBody();
            if (!response.getStatusCode().is2xxSuccessful() || body == null
                    || body.path("id").asText().isBlank() || body.path("short_url").asText().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Payment gateway did not return a valid checkout link");
            }
            return new PaymentLink(body.path("id").asText(), body.path("short_url").asText());
        } catch (RestClientException e) {
            log.error("Razorpay payment link creation failed for workshop registration {}", registration.getPaymentReference(), e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to start checkout with the payment gateway", e);
        }
    }

    private void verifyWebhookSignature(String rawBody, String signature) {
        if (razorpayWebhookSecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment webhook verification is not configured");
        }
        if (signature == null || signature.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing payment webhook signature");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(razorpayWebhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            byte[] supplied;
            try {
                supplied = HexFormat.of().parseHex(signature);
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid payment webhook signature");
            }
            if (!MessageDigest.isEqual(expected, supplied)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid payment webhook signature");
            }
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to verify payment webhook signature", ex);
        }
    }

    private Workshop findWorkshop(Long id) {
        return workshopRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workshop not found"));
    }

    private void copyRequest(WorkshopDtos.WorkshopRequest request, Workshop workshop, boolean creating) {
        workshop.setTitle(request.title().trim());
        workshop.setDescription(request.description());
        try {
            workshop.setLearningOutcomes(request.learningOutcomes() == null
                    ? "[]" : objectMapper.writeValueAsString(request.learningOutcomes()));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid workshop learning outcomes", e);
        }
        workshop.setDurationDays(request.durationDays());
        workshop.setMode(request.mode());
        workshop.setStartAt(request.startAt());
        workshop.setEndAt(request.endAt());
        workshop.setRegistrationDeadline(request.registrationDeadline());
        workshop.setVenue(request.venue());
        workshop.setCity(request.city());
        workshop.setOnlinePlatform(request.onlinePlatform());
        workshop.setInstructorName(request.instructorName().trim());
        workshop.setLanguage(request.language());
        workshop.setTargetAudience(request.targetAudience());
        workshop.setPrerequisites(request.prerequisites());
        workshop.setFeeAmount(request.feeAmount() == null ? DEFAULT_FEE : request.feeAmount());
        workshop.setCapacity(request.capacity());
        workshop.setCoverImageUrl(request.coverImageUrl());
        if (request.status() != null) {
            workshop.setPublished(request.status() == Workshop.WorkshopStatus.PUBLISHED);
        } else if (creating) {
            workshop.setPublished(false);
        }
        if (request.showOnLanding() != null) {
            workshop.setShowOnLanding(request.showOnLanding());
        } else if (creating) {
            workshop.setShowOnLanding(true);
        }
    }

    private WorkshopDtos.WorkshopResponse toWorkshopResponse(Workshop workshop) {
        List<String> learningOutcomes;
        try {
            learningOutcomes = workshop.getLearningOutcomes() == null ? List.of()
                    : objectMapper.readValue(workshop.getLearningOutcomes(), new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored workshop learning outcomes are invalid", e);
        }
        return new WorkshopDtos.WorkshopResponse(workshop.getId(), workshop.getTitle(),
                workshop.getDescription(), learningOutcomes, workshop.getDurationDays(), workshop.getMode(),
                workshop.getStartAt(), workshop.getEndAt(), workshop.getRegistrationDeadline(),
                workshop.getVenue(), workshop.getCity(), workshop.getOnlinePlatform(),
                workshop.getInstructorName(), workshop.getLanguage(), workshop.getTargetAudience(),
                workshop.getPrerequisites(), workshop.getFeeAmount(), workshop.getCapacity(),
                workshop.getCoverImageUrl(), workshop.isPublished()
                ? Workshop.WorkshopStatus.PUBLISHED : Workshop.WorkshopStatus.DRAFT,
                workshop.isShowOnLanding(), registrationRepository.countByWorkshopId(workshop.getId()));
    }

    private WorkshopDtos.AttendeeResponse toAttendeeResponse(WorkshopRegistration registration) {
        return new WorkshopDtos.AttendeeResponse(registration.getId(), registration.getFullName(),
                registration.getEmail(), registration.getMobile(), registration.getAmount(),
                registration.getPaymentStatus(), registration.getPaymentReference(),
                registration.getGatewayPaymentId(), registration.getPaidAt(), registration.getCreatedAt());
    }

    private record PaymentLink(String id, String checkoutUrl) {}
}

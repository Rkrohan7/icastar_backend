package com.icastar.platform.dto;

import com.icastar.platform.entity.Workshop;
import com.icastar.platform.entity.WorkshopRegistration;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class WorkshopDtos {
    private WorkshopDtos() {}

    public record WorkshopRequest(
            @NotBlank @Size(max = 200) String title,
            String description,
            List<@NotBlank @Size(max = 300) String> learningOutcomes,
            @Min(1) Integer durationDays,
            @NotNull Workshop.WorkshopMode mode,
            LocalDateTime startAt,
            LocalDateTime endAt,
            LocalDateTime registrationDeadline,
            @Size(max = 300) String venue,
            @Size(max = 150) String city,
            @Size(max = 200) String onlinePlatform,
            @NotBlank @Size(max = 150) String instructorName,
            @Size(max = 100) String language,
            String targetAudience,
            String prerequisites,
            @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal feeAmount,
            @Min(0) Integer capacity,
            @Size(max = 1000) String coverImageUrl,
            Workshop.WorkshopStatus status,
            Boolean showOnLanding) {}

    public record WorkshopResponse(
            Long id,
            String title,
            String description,
            List<String> learningOutcomes,
            Integer durationDays,
            Workshop.WorkshopMode mode,
            LocalDateTime startAt,
            LocalDateTime endAt,
            LocalDateTime registrationDeadline,
            String venue,
            String city,
            String onlinePlatform,
            String instructorName,
            String language,
            String targetAudience,
            String prerequisites,
            BigDecimal feeAmount,
            Integer capacity,
            String coverImageUrl,
            Workshop.WorkshopStatus status,
            boolean showOnLanding,
            long registeredCount) {}

    public record RegistrationRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 30) String mobile) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RegistrationResponse(
            Long registrationId,
            boolean paymentRequired,
            String checkoutUrl) {}

    public record AttendeeResponse(
            Long registrationId,
            String fullName,
            String email,
            String mobile,
            BigDecimal amount,
            WorkshopRegistration.PaymentStatus paymentStatus,
            String paymentReference,
            String gatewayPaymentId,
            LocalDateTime paidAt,
            LocalDateTime createdAt) {}

    public record PublicWorkshopResponse(
            boolean workshopsEnabled,
            boolean paymentsEnabled,
            List<WorkshopResponse> items) {}
}

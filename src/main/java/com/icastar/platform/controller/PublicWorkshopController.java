package com.icastar.platform.controller;

import com.icastar.platform.dto.WorkshopDtos;
import com.icastar.platform.service.WorkshopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/public/workshops")
@RequiredArgsConstructor
public class PublicWorkshopController {

    private final WorkshopService workshopService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getPublishedWorkshops() {
        return ResponseEntity.ok(Map.of("success", true, "data", workshopService.getPublicWorkshops()));
    }

    @PostMapping("/{id}/registrations")
    public ResponseEntity<Map<String, Object>> register(
            @PathVariable Long id, @Valid @RequestBody WorkshopDtos.RegistrationRequest request) {
        return ResponseEntity.ok(Map.of("success", true,
                "data", workshopService.register(id, request)));
    }

    @PostMapping("/payments/webhook")
    public ResponseEntity<Map<String, Object>> paymentWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        workshopService.processPaymentWebhook(rawBody, signature);
        return ResponseEntity.ok(Map.of("success", true));
    }
}

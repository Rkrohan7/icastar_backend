package com.icastar.platform.controller;

import com.icastar.platform.dto.WorkshopDtos;
import com.icastar.platform.entity.SystemSetting;
import com.icastar.platform.service.SystemSettingService;
import com.icastar.platform.service.WorkshopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminWorkshopController {

    private final WorkshopService workshopService;
    private final SystemSettingService systemSettingService;

    @GetMapping("/workshops")
    public ResponseEntity<Map<String, Object>> getWorkshops() {
        return ResponseEntity.ok(Map.of("success", true, "data", workshopService.getAllWorkshops()));
    }

    @GetMapping("/workshops/{id}")
    public ResponseEntity<Map<String, Object>> getWorkshop(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of("success", true, "data", workshopService.getWorkshop(id)));
    }

    @PostMapping("/workshops")
    public ResponseEntity<Map<String, Object>> createWorkshop(
            @Valid @RequestBody WorkshopDtos.WorkshopRequest request) {
        return ResponseEntity.ok(Map.of("success", true, "data", workshopService.createWorkshop(request)));
    }

    @PutMapping("/workshops/{id}")
    public ResponseEntity<Map<String, Object>> updateWorkshop(
            @PathVariable Long id, @Valid @RequestBody WorkshopDtos.WorkshopRequest request) {
        return ResponseEntity.ok(Map.of("success", true, "data", workshopService.updateWorkshop(id, request)));
    }

    @PatchMapping("/workshops/{id}/publish")
    public ResponseEntity<Map<String, Object>> publishWorkshop(
            @PathVariable Long id, @RequestBody Map<String, Boolean> request) {
        Boolean published = request.get("published");
        if (published == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "published is required"));
        }
        return ResponseEntity.ok(Map.of("success", true,
                "data", workshopService.setPublished(id, published)));
    }

    @DeleteMapping("/workshops/{id}")
    public ResponseEntity<Map<String, Object>> deleteWorkshop(@PathVariable Long id) {
        workshopService.deleteWorkshop(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Workshop deleted"));
    }

    @GetMapping("/workshops/{id}/registrations")
    public ResponseEntity<Map<String, Object>> getRegistrations(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of("success", true, "data", workshopService.getRegistrations(id)));
    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getWorkshopConfig() {
        Map<String, Object> config = Map.of(
                "workshopsEnabled", systemSettingService.getBooleanValueOrDefault("workshopsEnabled", true),
                "workshopPaymentsEnabled", systemSettingService.getBooleanValueOrDefault(
                        "workshopPaymentsEnabled", false));
        return ResponseEntity.ok(Map.of("success", true, "data", config));
    }

    @PutMapping("/config")
    public ResponseEntity<Map<String, Object>> updateWorkshopConfig(@RequestBody Map<String, Object> request) {
        String key = request.get("key") instanceof String value ? value : null;
        Object value = request.get("value");
        String category = request.get("category") instanceof String string ? string : null;
        if (key == null || value == null || !"WORKSHOPS".equals(category)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message",
                    "key, value, and category WORKSHOPS are required"));
        }
        if (!key.equals("workshopsEnabled") && !key.equals("workshopPaymentsEnabled")) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message",
                    "Only workshopsEnabled and workshopPaymentsEnabled may be updated"));
        }
        Boolean enabled = parseBoolean(value);
        if (enabled == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", key + " must be a boolean"));
        }
        systemSettingService.upsertSetting(key, enabled.toString(), SystemSetting.CATEGORY_WORKSHOPS, null);
        return getWorkshopConfig();
    }

    private Boolean parseBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String string) {
            if ("true".equalsIgnoreCase(string)) return true;
            if ("false".equalsIgnoreCase(string)) return false;
        }
        return null;
    }
}

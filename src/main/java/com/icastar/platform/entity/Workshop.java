package com.icastar.platform.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "workshops")
@Data
public class Workshop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "learning_outcomes", columnDefinition = "TEXT")
    private String learningOutcomes;

    @Column(name = "duration_days")
    private Integer durationDays;

    @Column(name = "workshop_mode", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private WorkshopMode mode = WorkshopMode.ONLINE;

    @Column(name = "start_at")
    private LocalDateTime startAt;

    @Column(name = "end_at")
    private LocalDateTime endAt;

    @Column(name = "registration_deadline")
    private LocalDateTime registrationDeadline;

    @Column(length = 300)
    private String venue;

    @Column(length = 150)
    private String city;

    @Column(name = "online_platform", length = 200)
    private String onlinePlatform;

    @Column(name = "instructor_name", nullable = false, length = 150)
    private String instructorName;

    @Column(length = 100)
    private String language;

    @Column(name = "target_audience", columnDefinition = "TEXT")
    private String targetAudience;

    @Column(columnDefinition = "TEXT")
    private String prerequisites;

    @Column(name = "fee_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal feeAmount = new BigDecimal("1499.00");

    private Integer capacity;

    @Column(name = "cover_image_url", length = 1000)
    private String coverImageUrl;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "show_on_landing", nullable = false)
    private boolean showOnLanding = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum WorkshopMode {
        ONLINE, OFFLINE, HYBRID
    }

    public enum WorkshopStatus {
        DRAFT, PUBLISHED
    }
}

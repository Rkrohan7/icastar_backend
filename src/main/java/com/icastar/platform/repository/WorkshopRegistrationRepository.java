package com.icastar.platform.repository;

import com.icastar.platform.entity.WorkshopRegistration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkshopRegistrationRepository extends JpaRepository<WorkshopRegistration, Long> {
    List<WorkshopRegistration> findByWorkshopIdOrderByCreatedAtDesc(Long workshopId);
    boolean existsByWorkshopId(Long workshopId);
    long countByWorkshopId(Long workshopId);
    java.util.Optional<WorkshopRegistration> findByPaymentReference(String paymentReference);
    java.util.Optional<WorkshopRegistration> findByGatewayPaymentLinkId(String gatewayPaymentLinkId);
}

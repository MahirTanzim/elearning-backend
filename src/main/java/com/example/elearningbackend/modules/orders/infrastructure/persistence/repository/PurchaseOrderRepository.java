package com.example.elearningbackend.modules.orders.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    // Locks the row until the transaction ends, so two payment confirmations cannot run at once.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);

    long countByUserIdAndStatus(Long userId, String status);
    
    @EntityGraph(attributePaths = "items")
    Optional<PurchaseOrder> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "items")
    List<PurchaseOrder> findByUserIdAndStatus(Long userId, String status);
}
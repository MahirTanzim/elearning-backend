package com.example.elearningbackend.modules.orders.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    boolean existsByCourseId(Long courseId);
    
}
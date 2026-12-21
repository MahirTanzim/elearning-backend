package com.example.elearningbackend.order.repository;
import com.example.elearningbackend.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    boolean existsByCourseId(Long courseId);
    
}
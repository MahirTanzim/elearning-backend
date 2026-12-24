package com.example.elearningbackend.modules.orders.presentation.dto;

import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class OrderDtos {

    private OrderDtos() {}

    public record CheckoutRequest(@NotNull Long courseId) {}

    /** status is ENROLLED (free course, done) or PAYMENT_REQUIRED (go to paymentUrl). */
    public record CheckoutResponse(String status, Long orderId, String paymentUrl) {}

    public record OrderSummary(
        Long id, String status, BigDecimal total, String currency, String courseTitle,
        LocalDateTime createdAt, LocalDateTime paidAt
    ) {
        public static OrderSummary from(PurchaseOrder o) {
            String title = o.getItems().isEmpty() ? "" : o.getItems().get(0).getCourseTitle();
            return new OrderSummary(o.getId(), o.getStatus(), o.getTotal(), o.getCurrency(),
                title, o.getCreatedAt(), o.getPaidAt());
        }
    }

    public record FakePaymentRequest(@NotNull Boolean success) {}
}


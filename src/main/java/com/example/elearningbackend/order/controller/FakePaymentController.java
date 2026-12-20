package com.example.elearningbackend.order.controller;

import com.example.elearningbackend.order.dto.OrderDtos.FakePaymentRequest;
import com.example.elearningbackend.order.dto.OrderDtos.OrderSummary;
import com.example.elearningbackend.order.service.OrderService;
import com.example.elearningbackend.order.service.PaymentService;

import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments/fake")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "fake")
public class FakePaymentController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    @PostMapping("/{orderId}/complete")
    public OrderSummary complete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long orderId,
                                 @Valid @RequestBody FakePaymentRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        orderService.getOwned(userId, orderId);   // 404 if this order is not yours

        if (request.success()) {
            paymentService.markPaid(orderId, "fake-" + UUID.randomUUID());
        } else {
            paymentService.markFailed(orderId);
        }
        return orderService.getOwned(userId, orderId);
    }
}
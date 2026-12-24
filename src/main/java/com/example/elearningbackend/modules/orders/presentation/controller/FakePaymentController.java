package com.example.elearningbackend.modules.orders.presentation.controller;

import com.example.elearningbackend.modules.orders.application.service.OrderService;
import com.example.elearningbackend.modules.orders.application.service.PaymentService;
import com.example.elearningbackend.modules.orders.presentation.dto.OrderDtos.FakePaymentRequest;
import com.example.elearningbackend.modules.orders.presentation.dto.OrderDtos.OrderSummary;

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
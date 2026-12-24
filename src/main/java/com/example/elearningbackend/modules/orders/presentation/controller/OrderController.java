package com.example.elearningbackend.modules.orders.presentation.controller;

import com.example.elearningbackend.modules.orders.application.service.OrderService;
import com.example.elearningbackend.modules.orders.presentation.dto.OrderDtos.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;

    @PostMapping
    public CheckoutResponse checkout(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CheckoutRequest request) {
        return service.checkout(Long.valueOf(jwt.getSubject()), request.courseId());
    }

    @GetMapping("/{id}")
    public OrderSummary get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.getOwned(Long.valueOf(jwt.getSubject()), id);
    }
}
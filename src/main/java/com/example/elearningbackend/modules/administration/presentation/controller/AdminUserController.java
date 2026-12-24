package com.example.elearningbackend.modules.administration.presentation.controller;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.example.elearningbackend.modules.administration.application.service.AdminUserService;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminDtos.RejectRequest;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminUserDtos.UserDetail;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminUserDtos.UserRow;
import com.example.elearningbackend.common.pagination.PageResponse;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService service;

    @GetMapping
    public PageResponse<UserRow> list(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) String role,
                                      @RequestParam(required = false) String status,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return service.list(q, role, status, page, size);
    }

    @GetMapping("/{id}")
    public UserDetail get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/ban")
    public UserDetail ban(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                          @Valid @RequestBody RejectRequest request) {
        return service.ban(adminId(jwt), id, request.reason());
    }

    @PostMapping("/{id}/unban")
    public UserDetail unban(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.unban(adminId(jwt), id);
    }

    @PostMapping("/{id}/suspend-instructor")
    public UserDetail suspendInstructor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                        @Valid @RequestBody RejectRequest request) {
        return service.suspendInstructor(adminId(jwt), id, request.reason());
    }

    @PostMapping("/{id}/reinstate-instructor")
    public UserDetail reinstateInstructor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.reinstateInstructor(adminId(jwt), id);
    }

    @DeleteMapping("/{id}")
    public UserDetail delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                             @RequestParam String reason) {
        return service.delete(adminId(jwt), id, reason);
    }

    private Long adminId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
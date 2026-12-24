package com.example.elearningbackend.modules.administration.presentation.controller;

import com.example.elearningbackend.modules.administration.application.service.AdminCourseService;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminCourseDtos;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminCourseDtos.*;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminDtos;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminDtos.RejectRequest;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/courses")
@RequiredArgsConstructor
public class AdminCourseController {

    private final AdminCourseService service;

    @GetMapping
    public List<AdminCourseSummary> list(@RequestParam(required = false) String status) {
        return service.list(status);
    }

    @GetMapping("/{id}")
    public AdminCourseDetail get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/approve")
    public AdminCourseDetail approve(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.approve(adminId(jwt), id);
    }

    @PostMapping("/{id}/reject")
    public AdminCourseDetail reject(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                    @Valid @RequestBody RejectRequest request) {
        return service.reject(adminId(jwt), id, request.reason());
    }

    @PostMapping("/{id}/unpublish")
    public AdminCourseDetail unpublish(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                       @Valid @RequestBody RejectRequest request) {
        return service.unpublish(adminId(jwt), id, request.reason());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                       @RequestParam String reason) {
        service.delete(adminId(jwt), id, reason);
    }

    private Long adminId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
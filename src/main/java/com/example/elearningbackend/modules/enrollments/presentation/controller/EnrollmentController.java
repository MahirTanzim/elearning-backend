package com.example.elearningbackend.modules.enrollments.presentation.controller;

import com.example.elearningbackend.modules.enrollments.application.service.EnrollmentService;
import com.example.elearningbackend.modules.enrollments.presentation.dto.EnrollmentDtos.EnrolledCourse;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService service;

    @GetMapping("/api/me/enrollments")
    public List<EnrolledCourse> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.myCourses(Long.valueOf(jwt.getSubject()));
    }
}
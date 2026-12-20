package com.example.elearningbackend.enrollment.controller;

import com.example.elearningbackend.enrollment.dto.EnrollmentDtos.EnrolledCourse;
import com.example.elearningbackend.enrollment.repository.EnrollmentRepository;
import com.example.elearningbackend.enrollment.entity.Enrollment;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentRepository enrollments;

    @GetMapping("/api/me/enrollments")
    @Transactional(readOnly = true)
    public List<EnrolledCourse> mine(@AuthenticationPrincipal Jwt jwt) {
        return enrollments.findByUserIdOrderByEnrolledAtDesc(Long.valueOf(jwt.getSubject())).stream()
            .filter(e -> Enrollment.ACTIVE.equals(e.getStatus()))
            .map(EnrolledCourse::from)
            .toList();
    }
}
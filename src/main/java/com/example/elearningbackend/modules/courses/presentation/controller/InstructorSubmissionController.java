package com.example.elearningbackend.modules.courses.presentation.controller;

import com.example.elearningbackend.modules.courses.application.service.CourseSubmissionService;
import com.example.elearningbackend.modules.courses.application.service.CourseSubmissionService.Readiness;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos.CourseDetail;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/instructor/courses/{courseId}")
@RequiredArgsConstructor
public class InstructorSubmissionController {

    private final CourseSubmissionService service;

    @GetMapping("/readiness")
    public CourseSubmissionService.Readiness readiness(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.readiness(Long.valueOf(jwt.getSubject()), courseId);
    }

    @PostMapping("/submit")
    public CourseDetail submit(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.submit(Long.valueOf(jwt.getSubject()), courseId);
    }

    @PostMapping("/withdraw")
    public CourseDetail withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.withdraw(Long.valueOf(jwt.getSubject()), courseId);
    }
}
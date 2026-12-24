package com.example.elearningbackend.modules.administration.presentation.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.example.elearningbackend.modules.administration.application.service.AdminReviewService;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final AdminReviewService service;

    @DeleteMapping("/courses/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourseReview(@AuthenticationPrincipal Jwt jwt, @PathVariable Long reviewId,
                                   @RequestParam String reason) {
        service.adminDeleteCourseReview(Long.valueOf(jwt.getSubject()), reviewId, reason);
    }

    @DeleteMapping("/instructors/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInstructorReview(@AuthenticationPrincipal Jwt jwt, @PathVariable Long reviewId,
                                       @RequestParam String reason) {
        service.adminDeleteInstructorReview(Long.valueOf(jwt.getSubject()), reviewId, reason);
    }
}
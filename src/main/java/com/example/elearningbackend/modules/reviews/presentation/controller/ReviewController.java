package com.example.elearningbackend.modules.reviews.presentation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.example.elearningbackend.modules.reviews.application.service.ReviewService;
import com.example.elearningbackend.modules.reviews.presentation.dto.ReviewDtos.RatingSummary;
import com.example.elearningbackend.modules.reviews.presentation.dto.ReviewDtos.ReviewRequest;
import com.example.elearningbackend.modules.reviews.presentation.dto.ReviewDtos.ReviewResult;
import com.example.elearningbackend.modules.reviews.presentation.dto.ReviewDtos.ReviewState;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService service;

    @GetMapping("/courses/{courseId}/mine")
    public ReviewState courseState(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.courseState(userId(jwt), courseId);
    }

    @PutMapping("/courses/{courseId}/mine")
    public ReviewResult saveCourse(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId,
            @Valid @RequestBody ReviewRequest request) {
        return service.saveCourseReview(userId(jwt), courseId, request);
    }

    @DeleteMapping("/courses/{courseId}/mine")
    public RatingSummary deleteCourse(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.deleteMyCourseReview(userId(jwt), courseId);
    }

    @GetMapping("/instructors/{instructorId}/mine")
    public ReviewState instructorState(@AuthenticationPrincipal Jwt jwt, @PathVariable Long instructorId) {
        return service.instructorState(userId(jwt), instructorId);
    }

    @PutMapping("/instructors/{instructorId}/mine")
    public ReviewResult saveInstructor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long instructorId,
            @Valid @RequestBody ReviewRequest request) {
        return service.saveInstructorReview(userId(jwt), instructorId, request);
    }

    @DeleteMapping("/instructors/{instructorId}/mine")
    public RatingSummary deleteInstructor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long instructorId) {
        return service.deleteMyInstructorReview(userId(jwt), instructorId);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
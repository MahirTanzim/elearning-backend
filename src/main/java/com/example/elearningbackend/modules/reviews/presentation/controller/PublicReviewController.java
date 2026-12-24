package com.example.elearningbackend.modules.reviews.presentation.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import com.example.elearningbackend.modules.reviews.application.service.ReviewService;
import com.example.elearningbackend.modules.reviews.presentation.dto.ReviewDtos.ReviewList;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicReviewController {

    private final ReviewService service;

    @GetMapping("/courses/{courseId}/reviews")
    public ReviewList course(@PathVariable Long courseId,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "5") int size) {
        return service.listForCourse(courseId, page, size);
    }

    @GetMapping("/instructors/{instructorId}/reviews")
    public ReviewList instructor(@PathVariable Long instructorId,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "5") int size) {
        return service.listForInstructor(instructorId, page, size);
    }
}
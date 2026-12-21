package com.example.elearningbackend.review.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import com.example.elearningbackend.review.dto.ReviewDtos.ReviewList;
import com.example.elearningbackend.review.service.ReviewService;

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
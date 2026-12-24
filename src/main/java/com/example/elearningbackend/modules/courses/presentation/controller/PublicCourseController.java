package com.example.elearningbackend.modules.courses.presentation.controller;

import com.example.elearningbackend.modules.courses.application.service.PublicCourseService;
import com.example.elearningbackend.modules.courses.presentation.dto.PublicCourseDtos;
import com.example.elearningbackend.modules.courses.presentation.dto.PublicCourseDtos.*;
import com.example.elearningbackend.common.pagination.PageResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/courses")
@RequiredArgsConstructor
public class PublicCourseController {

    private final PublicCourseService service;

    @GetMapping
    public PageResponse<CourseCard> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String level,
        @RequestParam(required = false) String price,
        @RequestParam(required = false) Long instructorId,
        @RequestParam(required = false) String sort,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size) {
        return service.search(q, category, level, price, instructorId, sort, page, size);
    }

    @GetMapping("/{slug}")
    public PublicCourse get(@PathVariable String slug) {
        return service.get(slug);
    }
}
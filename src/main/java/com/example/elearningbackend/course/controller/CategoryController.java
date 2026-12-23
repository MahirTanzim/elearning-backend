package com.example.elearningbackend.course.controller;

// import com.example.elearningbackend.course.dto.CourseDtos;
import com.example.elearningbackend.course.dto.CourseDtos.CategoryResponse;
import com.example.elearningbackend.course.repository.CategoryRepository;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryRepository categories;

    @GetMapping("/api/public/categories")
    public List<CategoryResponse> list() {
        return categories.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }
}
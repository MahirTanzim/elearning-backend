package com.example.elearningbackend.course.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.course.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderByNameAsc();
}
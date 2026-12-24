package com.example.elearningbackend.modules.courses.infrastructure.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderByNameAsc();
}
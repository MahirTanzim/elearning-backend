package com.example.elearningbackend.course.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.course.entity.Section;

public interface SectionRepository extends JpaRepository<Section, Long> {
}
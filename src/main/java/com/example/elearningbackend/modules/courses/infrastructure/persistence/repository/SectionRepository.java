package com.example.elearningbackend.modules.courses.infrastructure.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Section;

public interface SectionRepository extends JpaRepository<Section, Long> {
}
package com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.Qualification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QualificationRepository extends JpaRepository<Qualification, Long> {
}
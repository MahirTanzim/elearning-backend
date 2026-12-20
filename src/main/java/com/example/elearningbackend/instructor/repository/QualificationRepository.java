package com.example.elearningbackend.instructor.repository;

import com.example.elearningbackend.instructor.entity.Qualification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QualificationRepository extends JpaRepository<Qualification, Long> {
}
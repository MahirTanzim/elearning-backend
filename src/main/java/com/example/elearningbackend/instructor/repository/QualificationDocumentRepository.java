package com.example.elearningbackend.instructor.repository;

import com.example.elearningbackend.instructor.entity.QualificationDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QualificationDocumentRepository extends JpaRepository<QualificationDocument, Long> {
}
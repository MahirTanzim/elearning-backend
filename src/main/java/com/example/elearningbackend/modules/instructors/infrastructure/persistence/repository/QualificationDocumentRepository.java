package com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.QualificationDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QualificationDocumentRepository extends JpaRepository<QualificationDocument, Long> {
}
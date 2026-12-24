package com.example.elearningbackend.modules.administration.infrastructure.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.modules.administration.infrastructure.persistence.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop50ByOrderByIdDesc();
}
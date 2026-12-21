package com.example.elearningbackend.admin.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.admin.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop50ByOrderByIdDesc();
}
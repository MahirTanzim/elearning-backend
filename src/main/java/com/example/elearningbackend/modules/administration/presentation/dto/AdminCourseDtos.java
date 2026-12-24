package com.example.elearningbackend.modules.administration.presentation.dto;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos.CourseDetail;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class AdminCourseDtos {

    private AdminCourseDtos() {
    }

    public record AdminCourseSummary(
            Long id, String title, String status, BigDecimal price, String currency,
            String categoryName, String instructorName, LocalDateTime submittedAt) {
        public static AdminCourseSummary from(Course c) {
            return new AdminCourseSummary(c.getId(), c.getTitle(), c.getStatus(), c.getPrice(), c.getCurrency(),
                    c.getCategory().getName(), c.getInstructor().getUser().getFullName(), c.getSubmittedAt());
        }
    }

    public record AdminCourseDetail(
            CourseDetail course,
            Long instructorProfileId,
            String instructorName,
            String instructorEmail,
            LocalDateTime submittedAt,
            LocalDateTime publishedAt) {
        public static AdminCourseDetail from(Course c) {
            return new AdminCourseDetail(
                    CourseDetail.from(c),
                    c.getInstructor().getId(),
                    c.getInstructor().getUser().getFullName(),
                    c.getInstructor().getUser().getEmail(),
                    c.getSubmittedAt(),
                    c.getPublishedAt());
        }
    }
}
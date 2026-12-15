package com.example.elearningbackend.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.elearningbackend.course.Course;


public class AdminCourseDtos {
    private AdminCourseDtos() {
    }
    public record AdminCourseSummary(
        Long id, String title, String status, BigDecimal price, String currency,
        String categoryName, String instructorName, LocalDateTime submittedAt
    ) {
        public static AdminCourseSummary from(Course c) {
            return new AdminCourseSummary(c.getId(), c.getTitle(), c.getStatus(), c.getPrice(), c.getCurrency(),
                c.getCategory().getName(), c.getInstructor().getUser().getFullName(), c.getSubmittedAt());
        }
    }
}

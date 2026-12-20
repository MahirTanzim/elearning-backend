package com.example.elearningbackend.enrollment.dto;

import com.example.elearningbackend.course.dto.CourseDtos;
import com.example.elearningbackend.enrollment.entity.Enrollment;
import java.time.LocalDateTime;

// import org.hibernate.annotations.EmbeddedColumnNaming;

public final class EnrollmentDtos {

    private EnrollmentDtos() {}

    public record EnrolledCourse(
        Long courseId, String slug, String title, String thumbnailUrl, String instructorName,
        String level, String courseStatus, LocalDateTime enrolledAt
    ) {

        public static EnrolledCourse from(Enrollment e) {
            var c = e.getCourse();
            return new EnrolledCourse(c.getId(), c.getSlug(), c.getTitle(), CourseDtos.thumbnailUrlOf(c),
                c.getInstructor().getUser().getFullName(), c.getLevel(), c.getStatus(), e.getEnrolledAt());
        }
        
    }
}
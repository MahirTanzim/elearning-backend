package com.example.elearningbackend.modules.enrollments.presentation.dto;

import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.ProgressSummary;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import java.time.LocalDateTime;

// import org.hibernate.annotations.EmbeddedColumnNaming;

public final class EnrollmentDtos {

    private EnrollmentDtos() {}

    public record EnrolledCourse(
        Long courseId, String slug, String title, String thumbnailUrl, String instructorName,
        String level, String courseStatus, LocalDateTime enrolledAt,
        int progressPercent, int completedCount, int totalCount, LocalDateTime completedAt
    ) {
        public static EnrolledCourse from(Enrollment e, long done, long total) {
            var c = e.getCourse();
            ProgressSummary progress = ProgressSummary.of(done, total);
            return new EnrolledCourse(c.getId(), c.getSlug(), c.getTitle(), CourseDtos.thumbnailUrlOf(c),
                c.getInstructor().getUser().getFullName(), c.getLevel(), c.getStatus(), e.getEnrolledAt(),
                progress.progressPercent(), progress.completedCount(), progress.totalCount(), e.getCompletedAt());
        }
    }
}
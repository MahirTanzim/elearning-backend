package com.example.elearningbackend.modules.learning.presentation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public final class LearningDtos {

    private LearningDtos() {}

    // ---------- requests ----------

    public record PositionRequest(@NotNull @Min(0) @Max(86400) Integer positionSeconds) {}

    public record CompletedRequest(@NotNull Boolean completed) {}

    // ---------- responses ----------

    public record ProgressSummary(int progressPercent, int completedCount, int totalCount, boolean courseCompleted) {
        public static ProgressSummary of(long done, long total) {
            long safeDone = Math.min(done, total);
            int percent = total == 0 ? 0 : (int) (safeDone * 100 / total);
            return new ProgressSummary(percent, (int) safeDone, (int) total, total > 0 && safeDone == total);
        }
    }

    public record LearnLesson(
        Long id, String title, String type, int position, Integer durationSeconds,
        boolean hasFile, boolean completed, int positionSeconds
    ) {}

    public record LearnSection(Long id, String title, List<LearnLesson> lessons) {}

    public record LearnCourse(
        Long courseId, String slug, String title, String courseStatus,
        ProgressSummary progress, Long continueLessonId, List<LearnSection> sections
    ) {}

    public record LessonDetail(
        Long id, Long courseId, String title, String type, String description, String textContent,
        boolean hasFile, String fileName, String contentType, Integer durationSeconds,
        boolean completed, int positionSeconds, Long previousLessonId, Long nextLessonId
    ) {}

    public record CompletionResponse(boolean lessonCompleted, ProgressSummary progress) {}
}
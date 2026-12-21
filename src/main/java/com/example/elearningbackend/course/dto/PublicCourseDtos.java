package com.example.elearningbackend.course.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;


public final class PublicCourseDtos {

    private PublicCourseDtos() {}

    public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {}


    /** What anyone may know about a lesson. Never contains file names, keys or (non-preview) text. */
    public record PublicLesson(
        Long id, String title, String type, int position, boolean freePreview,
        Integer durationSeconds, boolean hasFile, String previewText
    ) {}

    public record PublicSection(Long id, String title, int position, List<PublicLesson> lessons) {}
        public record CourseCard(
        Long id, String slug, String title, String subtitle, String thumbnailUrl,
        BigDecimal price, String currency, String level, String language,
        String categoryName, String categorySlug,
        BigDecimal avgRating, int ratingCount,
        Long instructorId, String instructorName, String instructorAvatarUrl
    ) {}

    public record InstructorBox(
        Long id, String fullName, String avatarUrl, String headline, String expertise,
        BigDecimal avgRating, int ratingCount
    ) {}

    public record PublicCourse(
        Long id, String slug, String title, String subtitle, String description, String thumbnailUrl,
        BigDecimal price, String currency, String level, String language,
        String categoryName, String categorySlug,
        BigDecimal avgRating, int ratingCount,
        List<String> whatYouLearn, List<String> requirements,
        LocalDateTime publishedAt,
        int sectionCount, int lessonCount, long totalDurationSeconds,
        InstructorBox instructor, List<PublicSection> sections
    ) {}
}
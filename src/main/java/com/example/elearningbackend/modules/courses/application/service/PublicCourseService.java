package com.example.elearningbackend.modules.courses.application.service;

import com.example.elearningbackend.common.pagination.PageResponse;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Section;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos;
import com.example.elearningbackend.modules.courses.presentation.dto.PublicCourseDtos.*;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.users.application.util.AvatarUrls;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PublicCourseService {

    private static final Set<String> LEVELS = Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED", "ALL_LEVELS");
    private static final Set<String> PRICES = Set.of("free", "paid");
    private static final Set<String> SORTS = Set.of("newest", "price_asc", "price_desc", "title", "rating");
    private static final int MAX_SIZE = 24;
    private static final int MAX_QUERY_LENGTH = 100;

    private final CourseRepository courses;

    @Transactional(readOnly = true)
    public PageResponse<CourseCard> search(String q, String category, String level, String price,
            Long instructorId, String sort, int page, int size) {
        if (level != null && !LEVELS.contains(level))
            throw bad("Unknown level");
        if (price != null && !PRICES.contains(price))
            throw bad("Unknown price filter");
        String sortKey = (sort == null || sort.isBlank()) ? "newest" : sort;
        if (!SORTS.contains(sortKey))
            throw bad("Unknown sort");

        String text = q == null ? "" : q.trim();
        if (text.length() > MAX_QUERY_LENGTH)
            text = text.substring(0, MAX_QUERY_LENGTH);

        int safePage = Math.max(0, Math.min(page, 1000));
        int safeSize = Math.max(1, Math.min(size, MAX_SIZE));

        Page<Course> result = courses.findAll(
                filters(text, category, level, price, instructorId),
                PageRequest.of(safePage, safeSize, sortFor(sortKey)));

        return new PageResponse<>(
                result.getContent().stream().map(this::toCard).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public PublicCourse get(String slug) {
        Course c = courses.findBySlugAndStatus(slug, Course.PUBLISHED)
                .filter(this::instructorIsActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));

        InstructorProfile profile = c.getInstructor();
        User owner = profile.getUser();

        List<PublicSection> sections = c.getSections().stream()
                .sorted(Comparator.comparingInt(Section::getPosition))
                .map(s -> new PublicSection(s.getId(), s.getTitle(), s.getPosition(),
                        s.getLessons().stream()
                                .sorted(Comparator.comparingInt(Lesson::getPosition))
                                .map(this::toPublicLesson)
                                .toList()))
                .toList();

        int lessonCount = sections.stream().mapToInt(s -> s.lessons().size()).sum();
        long totalSeconds = sections.stream()
                .flatMap(s -> s.lessons().stream())
                .map(PublicLesson::durationSeconds)
                .filter(Objects::nonNull)
                .mapToLong(Integer::longValue)
                .sum();

        return new PublicCourse(
                c.getId(), c.getSlug(), c.getTitle(), c.getSubtitle(), c.getDescription(),
                CourseDtos.thumbnailUrlOf(c), c.getPrice(), c.getCurrency(), c.getLevel(), c.getLanguage(),
                c.getCategory().getName(), c.getCategory().getSlug(),
                c.getAvgRating(), c.getRatingCount(),
                lines(c.getWhatYouLearn()), lines(c.getRequirements()),
                c.getPublishedAt(), sections.size(), lessonCount, totalSeconds,
                new InstructorBox(profile.getId(), owner.getFullName(), AvatarUrls.of(owner),
                        profile.getHeadline(), profile.getExpertise(), profile.getAvgRating(),
                        profile.getRatingCount()),
                sections);
    }

    // ---------- helpers ----------

    private Specification<Course> filters(String text, String category, String level, String price, Long instructorId) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            Join<Course, InstructorProfile> instructor = root.join("instructor");
            Join<InstructorProfile, User> owner = instructor.join("user");

            // visibility rules: these three lines decide what the public may see
            p.add(cb.equal(root.get("status"), Course.PUBLISHED));
            p.add(cb.equal(instructor.get("applicationStatus"), InstructorProfile.APPROVED));
            p.add(cb.equal(owner.get("status"), "ACTIVE"));

            if (!text.isEmpty()) {
                String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("subtitle")), pattern, '\\'),
                        cb.like(cb.lower(owner.get("fullName")), pattern, '\\')));
            }
            if (category != null && !category.isBlank()) {
                p.add(cb.equal(root.join("category").get("slug"), category));
            }
            if (level != null) {
                p.add(cb.equal(root.get("level"), level));
            }
            if ("free".equals(price)) {
                p.add(cb.equal(root.<BigDecimal>get("price"), BigDecimal.ZERO));
            } else if ("paid".equals(price)) {
                p.add(cb.greaterThan(root.<BigDecimal>get("price"), BigDecimal.ZERO));
            }
            if (instructorId != null) {
                p.add(cb.equal(instructor.get("id"), instructorId));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    /**
     * Makes %, _ and \ plain characters, so a search for "%" does not match
     * everything.
     */
    private String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private Sort sortFor(String key) {
        // "id" is the final tie-breaker so pages never repeat or skip a course
        return switch (key) {
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.desc("publishedAt"), Sort.Order.desc("id"));
            case "price_desc" ->
                Sort.by(Sort.Order.desc("price"), Sort.Order.desc("publishedAt"), Sort.Order.desc("id"));
            case "title" -> Sort.by(Sort.Order.asc("title"), Sort.Order.desc("id"));
            case "rating" -> Sort.by(Sort.Order.desc("avgRating"), Sort.Order.desc("ratingCount"),
                    Sort.Order.desc("publishedAt"), Sort.Order.desc("id"));
            default -> Sort.by(Sort.Order.desc("publishedAt"), Sort.Order.desc("id"));
        };
    }

    private boolean instructorIsActive(Course c) {
        return InstructorProfile.APPROVED.equals(c.getInstructor().getApplicationStatus())
                && "ACTIVE".equals(c.getInstructor().getUser().getStatus());
    }

    private CourseCard toCard(Course c) {
        User owner = c.getInstructor().getUser();
        return new CourseCard(
                c.getId(), c.getSlug(), c.getTitle(), c.getSubtitle(), CourseDtos.thumbnailUrlOf(c),
                c.getPrice(), c.getCurrency(), c.getLevel(), c.getLanguage(),
                c.getCategory().getName(), c.getCategory().getSlug(),
                c.getAvgRating(), c.getRatingCount(),
                c.getInstructor().getId(), owner.getFullName(), AvatarUrls.of(owner));
    }

    private PublicLesson toPublicLesson(Lesson l) {
        // the text of a lesson is public only when the instructor marked it as a free
        // preview
        String previewText = l.isFreePreview() && "TEXT".equals(l.getType()) ? l.getTextContent() : null;
        return new PublicLesson(l.getId(), l.getTitle(), l.getType(), l.getPosition(),
                l.isFreePreview(), l.getDurationSeconds(), l.getFileKey() != null, previewText);
    }

    private List<String> lines(String text) {
        if (text == null)
            return List.of();
        return Arrays.stream(text.split("\\R")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
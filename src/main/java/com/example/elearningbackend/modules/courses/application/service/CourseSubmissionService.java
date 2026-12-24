package com.example.elearningbackend.modules.courses.application.service;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Section;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos.CourseDetail;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


@Service
@RequiredArgsConstructor
public class CourseSubmissionService {
    private static final Set<String> SUBMITTABLE = Set.of(Course.DRAFT, Course.REJECTED, Course.UNPUBLISHED);

    public record Readiness(boolean ready, List<String> problems) {
    }

    private final CourseService courseService;
    private final CourseRepository courses;

    @Transactional(readOnly = true)
    public Readiness readiness(Long userId, Long courseId) {
        List<String> problems = problems(courseService.ownedCourse(userId, courseId));
        return new Readiness(problems.isEmpty(), problems);
    }

    @Transactional
    public CourseDetail submit(Long userId, Long courseId) {
        Course course = courseService.ownedCourse(userId, courseId);

        if (!SUBMITTABLE.contains(course.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This course is already " + course.getStatus());
        }
        List<String> problems = problems(course);
        if (!problems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The course is not ready: " + String.join("; ", problems));
        }

        course.setStatus(Course.SUBMITTED);
        course.setSubmittedAt(LocalDateTime.now());
        course.setRejectionReason(null);
        return CourseDetail.from(courses.saveAndFlush(course));
    }

    @Transactional
    public CourseDetail withdraw(Long userId, Long courseId) {
        Course course = courseService.ownedCourse(userId, courseId);
        if (!Course.SUBMITTED.equals(course.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a submitted course can be withdrawn");
        }
        course.setStatus(Course.DRAFT);
        return CourseDetail.from(courses.saveAndFlush(course));
    }

    private List<String> problems(Course c) {
        List<String> problems = new ArrayList<>();

        if (c.getDescription() == null || c.getDescription().length() < 50) {
            problems.add("Write a description of at least 50 characters");
        }
        if (c.getWhatYouLearn() == null) {
            problems.add("Add what learners will learn");
        }
        if (c.getThumbnailKey() == null) {
            problems.add("Upload a thumbnail");
        }
        if (c.getSections().isEmpty()) {
            problems.add("Add at least one section");
        }

        c.getSections().stream().sorted(Comparator.comparingInt(Section::getPosition)).forEach(section -> {
            if (section.getLessons().isEmpty()) {
                problems.add("Section \"" + section.getTitle() + "\" has no lessons");
            }
            section.getLessons().stream().sorted(Comparator.comparingInt(Lesson::getPosition)).forEach(lesson -> {
                boolean file = "VIDEO".equals(lesson.getType()) || "PDF".equals(lesson.getType());
                if (file && lesson.getFileKey() == null) {
                    problems.add("Lesson \"" + lesson.getTitle() + "\" has no file");
                }
                if ("TEXT".equals(lesson.getType())
                        && (lesson.getTextContent() == null || lesson.getTextContent().length() < 20)) {
                    problems.add("Lesson \"" + lesson.getTitle() + "\" needs text content (at least 20 characters)");
                }
            });
        });
        return problems;
    }
}

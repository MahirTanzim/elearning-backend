package com.example.elearningbackend.modules.learning.application.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Section;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.LessonRepository;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.learning.infrastructure.persistence.entity.LessonProgress;
import com.example.elearningbackend.modules.learning.infrastructure.persistence.repository.LessonProgressRepository;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.CompletionResponse;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.LearnCourse;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.LearnLesson;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.LearnSection;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.LessonDetail;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.ProgressSummary;

@Service
@RequiredArgsConstructor
public class LearningService {

    private static final int MAX_POSITION_SECONDS = 12 * 60 * 60;

    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository progressRepo;
    private final LessonRepository lessons;

    // ---------- reading ----------

    @Transactional(readOnly = true)
    public LearnCourse getCourse(Long userId, Long courseId) {
        Enrollment e = enrollments.findByUserIdAndCourseIdAndStatus(userId, courseId, Enrollment.ACTIVE)
            .orElseThrow(this::notFound);
        Course course = e.getCourse();

        Map<Long, LessonProgress> byLesson = progressRepo.findByEnrollmentId(e.getId()).stream()
            .collect(Collectors.toMap(LessonProgress::getLessonId, Function.identity()));

        List<Lesson> flat = orderedLessons(course);
        long done = flat.stream().filter(l -> isDone(byLesson.get(l.getId()))).count();

        List<LearnSection> sections = course.getSections().stream()
            .sorted(Comparator.comparingInt(Section::getPosition))
            .map(s -> new LearnSection(s.getId(), s.getTitle(),
                s.getLessons().stream()
                    .sorted(Comparator.comparingInt(Lesson::getPosition))
                    .map(l -> {
                        LessonProgress p = byLesson.get(l.getId());
                        return new LearnLesson(l.getId(), l.getTitle(), l.getType(), l.getPosition(),
                            l.getDurationSeconds(), l.getFileKey() != null, isDone(p),
                            p == null ? 0 : p.getPositionSeconds());
                    })
                    .toList()))
            .toList();

        return new LearnCourse(course.getId(), course.getSlug(), course.getTitle(), course.getStatus(),
            ProgressSummary.of(done, flat.size()), continueLesson(e, flat, byLesson), sections);
    }

    @Transactional(readOnly = true)
    public LessonDetail getLesson(Long userId, Long lessonId) {
        Lesson lesson = findLesson(lessonId);
        Course course = lesson.getSection().getCourse();
        Enrollment e = enrollments.findByUserIdAndCourseIdAndStatus(userId, course.getId(), Enrollment.ACTIVE)
            .orElseThrow(this::notFound);

        LessonProgress p = progressRepo.findByEnrollmentIdAndLessonId(e.getId(), lessonId).orElse(null);

        List<Lesson> flat = orderedLessons(course);
        int index = -1;
        for (int i = 0; i < flat.size(); i++) {
            if (flat.get(i).getId().equals(lessonId)) index = i;
        }
        Long previous = index > 0 ? flat.get(index - 1).getId() : null;
        Long next = index >= 0 && index < flat.size() - 1 ? flat.get(index + 1).getId() : null;

        return new LessonDetail(
            lesson.getId(), course.getId(), lesson.getTitle(), lesson.getType(), lesson.getDescription(),
            "TEXT".equals(lesson.getType()) ? lesson.getTextContent() : null,
            lesson.getFileKey() != null, lesson.getFileName(), lesson.getFileContentType(),
            lesson.getDurationSeconds(), isDone(p), p == null ? 0 : p.getPositionSeconds(), previous, next);
    }

    // ---------- writing ----------

    /** Remembers which lesson the learner opened last. This is what "Continue" uses. */
    @Transactional
    public void open(Long userId, Long lessonId) {
        Lesson lesson = findLesson(lessonId);
        Enrollment e = lockEnrollment(userId, lesson.getSection().getCourse().getId());
        touch(e, lessonId);
    }

    @Transactional
    public void savePosition(Long userId, Long lessonId, int seconds) {
        Lesson lesson = findLesson(lessonId);
        if (!"VIDEO".equals(lesson.getType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only video lessons have a position");
        }
        Enrollment e = lockEnrollment(userId, lesson.getSection().getCourse().getId());

        // never trust the number from the browser: keep it between 0 and the lesson length
        int max = lesson.getDurationSeconds() != null ? lesson.getDurationSeconds() : MAX_POSITION_SECONDS;
        progressFor(e, lessonId).setPositionSeconds(Math.max(0, Math.min(seconds, max)));
        touch(e, lessonId);
    }

    @Transactional
    public CompletionResponse setCompleted(Long userId, Long lessonId, boolean completed) {
        Lesson lesson = findLesson(lessonId);
        Course course = lesson.getSection().getCourse();
        Enrollment e = lockEnrollment(userId, course.getId());

        LessonProgress p = progressFor(e, lessonId);
        if (completed && !p.isCompleted()) {
            p.setCompleted(true);
            p.setCompletedAt(LocalDateTime.now());
        } else if (!completed && p.isCompleted()) {
            p.setCompleted(false);
            p.setCompletedAt(null);
        }
        touch(e, lessonId);

        progressRepo.flush();   // so the count below sees the change we just made
        ProgressSummary summary = ProgressSummary.of(
            progressRepo.countByEnrollmentIdAndCompletedTrue(e.getId()),
            lessons.countBySectionCourseId(course.getId()));

        if (summary.courseCompleted()) {
            if (e.getCompletedAt() == null) e.setCompletedAt(LocalDateTime.now());
        } else {
            e.setCompletedAt(null);
        }
        return new CompletionResponse(p.isCompleted(), summary);
    }

    // ---------- helpers ----------

    private Lesson findLesson(Long lessonId) {
        return lessons.findById(lessonId).orElseThrow(this::notFound);
    }

    /** 404 both when the course does not exist and when you do not own it: we reveal nothing. */
    private Enrollment lockEnrollment(Long userId, Long courseId) {
        return enrollments.findActiveForUpdate(userId, courseId).orElseThrow(this::notFound);
    }

    private LessonProgress progressFor(Enrollment e, Long lessonId) {
        return progressRepo.findByEnrollmentIdAndLessonId(e.getId(), lessonId).orElseGet(() -> {
            LessonProgress p = new LessonProgress();
            p.setEnrollmentId(e.getId());
            p.setLessonId(lessonId);
            return progressRepo.save(p);
        });
    }

    private void touch(Enrollment e, Long lessonId) {
        e.setLastLessonId(lessonId);
        e.setLastAccessedAt(LocalDateTime.now());
    }

    private boolean isDone(LessonProgress p) {
        return p != null && p.isCompleted();
    }

    private List<Lesson> orderedLessons(Course course) {
        return course.getSections().stream()
            .sorted(Comparator.comparingInt(Section::getPosition))
            .flatMap(s -> s.getLessons().stream().sorted(Comparator.comparingInt(Lesson::getPosition)))
            .toList();
    }

    /** The lesson opened last; otherwise the first unfinished one; otherwise the first lesson. */
    private Long continueLesson(Enrollment e, List<Lesson> flat, Map<Long, LessonProgress> byLesson) {
        Long last = e.getLastLessonId();
        if (last != null && flat.stream().anyMatch(l -> l.getId().equals(last))) {
            return last;
        }
        return flat.stream()
            .filter(l -> !isDone(byLesson.get(l.getId())))
            .map(Lesson::getId)
            .findFirst()
            .orElse(flat.isEmpty() ? null : flat.get(0).getId());
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found");
    }
}
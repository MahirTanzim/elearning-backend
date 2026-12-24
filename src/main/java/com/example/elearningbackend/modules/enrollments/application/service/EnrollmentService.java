package com.example.elearningbackend.modules.enrollments.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.LessonRepository;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.enrollments.presentation.dto.EnrollmentDtos.EnrolledCourse;
import com.example.elearningbackend.modules.learning.infrastructure.persistence.repository.LessonProgressRepository;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final LessonRepository lessons;
    private final LessonProgressRepository progress;

    @Transactional(readOnly = true)
    public List<EnrolledCourse> myCourses(Long userId) {
        List<Enrollment> list = enrollments.findByUserIdOrderByEnrolledAtDesc(userId).stream()
            .filter(e -> Enrollment.ACTIVE.equals(e.getStatus()))
            .toList();
        if (list.isEmpty()) return List.of();

        // two queries for the whole list, instead of two queries per course
        Map<Long, Long> totals = toMap(lessons.countByCourseIds(
            list.stream().map(e -> e.getCourse().getId()).toList()));
        Map<Long, Long> done = toMap(progress.countCompletedByEnrollmentIds(
            list.stream().map(Enrollment::getId).toList()));

        return list.stream()
            .map(e -> EnrolledCourse.from(e,
                done.getOrDefault(e.getId(), 0L),
                totals.getOrDefault(e.getCourse().getId(), 0L)))
            .toList();
    }

    private Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return map;
    }
}
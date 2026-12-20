package com.example.elearningbackend.enrollment.repository;

import com.example.elearningbackend.enrollment.entity.Enrollment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByUserIdAndCourseId(Long userId, Long courseId);

    boolean existsByUserIdAndCourseIdAndStatus(Long userId, Long courseId, String status);

    boolean existsByCourseId(Long courseId);

    @EntityGraph(attributePaths = {"course", "course.instructor", "course.instructor.user"})
    List<Enrollment> findByUserIdOrderByEnrolledAtDesc(Long userId);
}
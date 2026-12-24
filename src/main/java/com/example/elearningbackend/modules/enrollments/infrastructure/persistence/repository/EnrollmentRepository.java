package com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByUserIdAndCourseId(Long userId, Long courseId);

    boolean existsByUserIdAndCourseIdAndStatus(Long userId, Long courseId, String status);

    boolean existsByCourseId(Long courseId);

    long countByUserId(Long userId);
    Optional<Enrollment> findByUserIdAndCourseIdAndStatus(Long userId, Long courseId, String status);

    // Locks the row until the transaction ends, so two progress saves cannot run at
    // the same time.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollment e where e.user.id = :userId and e.course.id = :courseId and e.status = 'ACTIVE'")
    Optional<Enrollment> findActiveForUpdate(@Param("userId") Long userId, @Param("courseId") Long courseId);

    @EntityGraph(attributePaths = { "course", "course.instructor", "course.instructor.user" })
    List<Enrollment> findByUserIdOrderByEnrolledAtDesc(Long userId);

    boolean existsByUserIdAndCourseInstructorIdAndStatus(Long userId, Long instructorId, String status);
}
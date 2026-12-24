package com.example.elearningbackend.modules.learning.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.learning.infrastructure.persistence.entity.LessonProgress;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    List<LessonProgress> findByEnrollmentId(Long enrollmentId);

    Optional<LessonProgress> findByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);

    long countByEnrollmentIdAndCompletedTrue(Long enrollmentId);

    // one query for many enrollments: rows of [enrollmentId, completedCount]
    @Query("select p.enrollmentId, count(p) from LessonProgress p "
            + "where p.enrollmentId in :ids and p.completed = true group by p.enrollmentId")
    List<Object[]> countCompletedByEnrollmentIds(@Param("ids") Collection<Long> ids);

    @Query("select count(p) from LessonProgress p, Enrollment e "
            + "where p.enrollmentId = e.id and e.user.id = :userId "
            + "and e.course.instructor.id = :instructorId and e.status = 'ACTIVE' and p.completed = true")
    long countCompletedForInstructor(@Param("userId") Long userId, @Param("instructorId") Long instructorId);
}
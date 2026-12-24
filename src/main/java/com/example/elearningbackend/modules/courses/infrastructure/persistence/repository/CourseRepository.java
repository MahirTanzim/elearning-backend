package com.example.elearningbackend.modules.courses.infrastructure.persistence.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;

import jakarta.persistence.LockModeType;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    @EntityGraph(attributePaths = "category")
    List<Course> findByInstructorUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<Course> findByIdAndInstructorUserId(Long id, Long userId);

    boolean existsBySlug(String slug);

    long countByInstructorId(Long instructorId);

    long countByInstructorUserId(Long userId);


    @EntityGraph(attributePaths = {"category", "instructor", "instructor.user"})
    List<Course> findByStatusOrderBySubmittedAtAsc(String status);

    // The same query as the inherited one, but it loads category, instructor and user together,
    // so a page of 12 cards does not trigger dozens of extra queries.
    @Override
    @EntityGraph(attributePaths = {"category", "instructor", "instructor.user"})
    Page<Course> findAll(Specification<Course> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "instructor", "instructor.user"})
    Optional<Course> findBySlugAndStatus(String slug, String status);
        // Locks the row until the transaction ends, so two reviews cannot update the average at once.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Course c where c.id = :id")
    Optional<Course> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("update Course c set c.avgRating = :avg, c.ratingCount = :total where c.id = :id")
    void updateRating(@Param("id") Long id, @Param("avg") BigDecimal avg, @Param("total") int total);
}
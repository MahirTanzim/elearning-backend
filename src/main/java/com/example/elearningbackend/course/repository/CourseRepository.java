package com.example.elearningbackend.course.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.example.elearningbackend.course.entity.Course;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    @EntityGraph(attributePaths = "category")
    List<Course> findByInstructorUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<Course> findByIdAndInstructorUserId(Long id, Long userId);

    boolean existsBySlug(String slug);

    long countByInstructorId(Long instructorId);

    @EntityGraph(attributePaths = {"category", "instructor", "instructor.user"})
    List<Course> findByStatusOrderBySubmittedAtAsc(String status);

    // The same query as the inherited one, but it loads category, instructor and user together,
    // so a page of 12 cards does not trigger dozens of extra queries.
    @Override
    @EntityGraph(attributePaths = {"category", "instructor", "instructor.user"})
    Page<Course> findAll(Specification<Course> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "instructor", "instructor.user"})
    Optional<Course> findBySlugAndStatus(String slug, String status);
}
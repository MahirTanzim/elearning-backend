package com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.elearningbackend.modules.reviews.infrastructure.persistence.projection.RatingBucket;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.projection.RatingStats;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.entity.CourseReview;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    Optional<CourseReview> findByCourseIdAndUserId(Long courseId, Long userId);

    @EntityGraph(attributePaths = "user")
    Page<CourseReview> findByCourseIdAndUserStatus(Long courseId, String userStatus, Pageable pageable);

    List<CourseReview> findByUserId(Long userId);

    long countByUserId(Long userId);

    @Query("select avg(r.rating) as average, count(r) as total from CourseReview r "
         + "where r.course.id = :courseId and r.user.status = 'ACTIVE'")
    RatingStats stats(@Param("courseId") Long courseId);

    @Query("select r.rating as rating, count(r) as total from CourseReview r "
         + "where r.course.id = :courseId and r.user.status = 'ACTIVE' group by r.rating")
    List<RatingBucket> distribution(@Param("courseId") Long courseId);
}
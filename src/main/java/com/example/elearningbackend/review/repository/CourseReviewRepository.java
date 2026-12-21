package com.example.elearningbackend.review.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.elearningbackend.review.RatingBucket;
import com.example.elearningbackend.review.RatingStats;
import com.example.elearningbackend.review.entity.CourseReview;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    Optional<CourseReview> findByCourseIdAndUserId(Long courseId, Long userId);

    @EntityGraph(attributePaths = "user")
    Page<CourseReview> findByCourseId(Long courseId, Pageable pageable);

    @Query("select avg(r.rating) as average, count(r) as total from CourseReview r where r.course.id = :courseId")
    RatingStats stats(@Param("courseId") Long courseId);

    @Query("select r.rating as rating, count(r) as total from CourseReview r "
         + "where r.course.id = :courseId group by r.rating")
    List<RatingBucket> distribution(@Param("courseId") Long courseId);
}
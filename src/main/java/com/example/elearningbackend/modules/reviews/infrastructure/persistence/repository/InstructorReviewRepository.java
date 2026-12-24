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
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.entity.InstructorReview;

public interface InstructorReviewRepository extends JpaRepository<InstructorReview, Long> {

    Optional<InstructorReview> findByInstructorIdAndUserId(Long instructorId, Long userId);

    @EntityGraph(attributePaths = "user")
    Page<InstructorReview> findByInstructorIdAndUserStatus(Long instructorId, String userStatus, Pageable pageable);

    List<InstructorReview> findByUserId(Long userId);

    long countByUserId(Long userId);

    @Query("select avg(r.rating) as average, count(r) as total from InstructorReview r "
         + "where r.instructor.id = :instructorId and r.user.status = 'ACTIVE'")
    RatingStats stats(@Param("instructorId") Long instructorId);

    @Query("select r.rating as rating, count(r) as total from InstructorReview r "
         + "where r.instructor.id = :instructorId and r.user.status = 'ACTIVE' group by r.rating")
    List<RatingBucket> distribution(@Param("instructorId") Long instructorId);
}
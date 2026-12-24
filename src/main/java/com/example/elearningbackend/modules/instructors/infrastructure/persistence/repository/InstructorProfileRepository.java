package com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;

import jakarta.persistence.LockModeType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstructorProfileRepository extends JpaRepository<InstructorProfile, Long> {

        Optional<InstructorProfile> findByUserId(Long userId);

        @EntityGraph(attributePaths = "user")
        List<InstructorProfile> findByApplicationStatusOrderBySubmittedAtAsc(String status);

        // public pages: approved profiles whose account is also active (banned people
        // disappear)
        @EntityGraph(attributePaths = "user")
        List<InstructorProfile> findTop50ByApplicationStatusAndUserStatusOrderByReviewedAtDesc(
                        String applicationStatus, String userStatus);

        @EntityGraph(attributePaths = "user")
        Optional<InstructorProfile> findByIdAndApplicationStatusAndUserStatus(
                        Long id, String applicationStatus, String userStatus);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select p from InstructorProfile p where p.id = :id")
        Optional<InstructorProfile> findByIdForUpdate(@Param("id") Long id);

        @Modifying
        @Query("update InstructorProfile p set p.avgRating = :avg, p.ratingCount = :total where p.id = :id")
        void updateRating(@Param("id") Long id, @Param("avg") BigDecimal avg, @Param("total") int total);
}
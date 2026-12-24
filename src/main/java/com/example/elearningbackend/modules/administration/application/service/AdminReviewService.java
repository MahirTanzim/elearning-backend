package com.example.elearningbackend.modules.administration.application.service;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository.InstructorProfileRepository;
import com.example.elearningbackend.modules.reviews.application.service.ReviewService;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.entity.CourseReview;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.entity.InstructorReview;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository.CourseReviewRepository;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository.InstructorReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminReviewService {

    private final CourseReviewRepository courseReviews;
    private final InstructorReviewRepository instructorReviews;
    private final CourseRepository courses;
    private final InstructorProfileRepository instructors;
    private final ReviewService reviewService;
    private final AuditService audit;

    @Transactional
    public void adminDeleteCourseReview(Long adminId, Long reviewId, String reason) {
        CourseReview review = courseReviews.findById(reviewId).orElseThrow(this::notFound);
        Long courseId = review.getCourse().getId();
        courses.findByIdForUpdate(courseId).orElseThrow(this::notFound);
        String cleanReason = cleanReason(reason);

        audit.log(adminId, "DELETE_COURSE_REVIEW", "COURSE_REVIEW", reviewId,
                review.getCourse().getTitle() + " | " + review.getUser().getEmail() + " | " + review.getRating()
                        + " stars | " + excerpt(review.getComment()) + " | reason: " + cleanReason);

        courseReviews.delete(review);
        courseReviews.flush();
        reviewService.recalculateCourse(courseId);
    }

    @Transactional
    public void adminDeleteInstructorReview(Long adminId, Long reviewId, String reason) {
        InstructorReview review = instructorReviews.findById(reviewId).orElseThrow(this::notFound);
        Long instructorId = review.getInstructor().getId();
        instructors.findByIdForUpdate(instructorId).orElseThrow(this::notFound);
        String cleanReason = cleanReason(reason);

        audit.log(adminId, "DELETE_INSTRUCTOR_REVIEW", "INSTRUCTOR_REVIEW", reviewId,
                review.getInstructor().getUser().getEmail() + " | " + review.getUser().getEmail() + " | "
                        + review.getRating() + " stars | " + excerpt(review.getComment()) + " | reason: "
                        + cleanReason);

        instructorReviews.delete(review);
        instructorReviews.flush();
        reviewService.recalculateInstructor(instructorId);
    }

    private String excerpt(String comment) {
        if (comment == null)
            return "(no comment)";
        return comment.length() > 200 ? comment.substring(0, 200) + "..." : comment;
    }

    private String cleanReason(String reason) {
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.length() < 10 || trimmed.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please give a reason of 10-1000 characters");
        }
        return trimmed;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found");
    }
}

package com.example.elearningbackend.review.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.elearningbackend.admin.service.AuditService;
import com.example.elearningbackend.course.dto.PublicCourseDtos.PageResponse;
import com.example.elearningbackend.course.entity.Course;
import com.example.elearningbackend.course.repository.CourseRepository;
import com.example.elearningbackend.enrollment.entity.Enrollment;
import com.example.elearningbackend.enrollment.repository.EnrollmentRepository;
import com.example.elearningbackend.enrollment.repository.LessonProgressRepository;
import com.example.elearningbackend.instructor.entity.InstructorProfile;
import com.example.elearningbackend.instructor.repository.InstructorProfileRepository;
import com.example.elearningbackend.review.RatingBucket;
import com.example.elearningbackend.review.RatingStats;
import com.example.elearningbackend.review.dto.ReviewDtos.MyReview;
import com.example.elearningbackend.review.dto.ReviewDtos.RatingSummary;
import com.example.elearningbackend.review.dto.ReviewDtos.ReviewItem;
import com.example.elearningbackend.review.dto.ReviewDtos.ReviewList;
import com.example.elearningbackend.review.dto.ReviewDtos.ReviewRequest;
import com.example.elearningbackend.review.dto.ReviewDtos.ReviewResult;
import com.example.elearningbackend.review.dto.ReviewDtos.ReviewState;
import com.example.elearningbackend.review.dto.ReviewDtos.StarCount;
import com.example.elearningbackend.review.entity.CourseReview;
import com.example.elearningbackend.review.entity.InstructorReview;
import com.example.elearningbackend.review.repository.CourseReviewRepository;
import com.example.elearningbackend.review.repository.InstructorReviewRepository;
import com.example.elearningbackend.user.entity.User;
import com.example.elearningbackend.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final int MAX_PAGE_SIZE = 50;

    private final CourseReviewRepository courseReviews;
    private final InstructorReviewRepository instructorReviews;
    private final CourseRepository courses;
    private final InstructorProfileRepository instructors;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository progress;
    private final AuditService audit;

    // =====================================================================
    // Public lists
    // =====================================================================

    @Transactional(readOnly = true)
    public ReviewList listForCourse(Long courseId, int page, int size) {
        Course course = courses.findById(courseId).filter(this::coursePublic).orElseThrow(this::notFound);
        Page<CourseReview> result = courseReviews.findByCourseIdAndUserStatus(course.getId(), "ACTIVE",
                pageRequest(page, size));
        return new ReviewList(courseSummary(course.getId()), toPage(result.map(r -> new ReviewItem(r.getId(),
                displayName(r.getUser()), r.getRating(), r.getComment(), r.getCreatedAt()))));
    }

    @Transactional(readOnly = true)
    public ReviewList listForInstructor(Long instructorId, int page, int size) {
        InstructorProfile p = instructors.findById(instructorId).filter(this::instructorPublic)
                .orElseThrow(this::notFound);
        Page<InstructorReview> result = instructorReviews.findByInstructorIdAndUserStatus(p.getId(), "ACTIVE",
                pageRequest(page, size));
        return new ReviewList(instructorSummary(p.getId()), toPage(result.map(r -> new ReviewItem(r.getId(),
                displayName(r.getUser()), r.getRating(), r.getComment(), r.getCreatedAt()))));
    }

    // =====================================================================
    // Course reviews (the learner's own)
    // =====================================================================

    @Transactional(readOnly = true)
    public ReviewState courseState(Long userId, Long courseId) {
        Course course = courses.findById(courseId).orElseThrow(this::notFound);
        String blocker = courseBlocker(userId, course);
        MyReview mine = courseReviews.findByCourseIdAndUserId(courseId, userId).map(this::courseMine).orElse(null);
        return new ReviewState(blocker == null, blocker, mine);
    }

    @Transactional
    public ReviewResult saveCourseReview(Long userId, Long courseId, ReviewRequest request) {
        User user = activeUser(userId);
        Course course = courses.findByIdForUpdate(courseId).orElseThrow(this::notFound);

        String blocker = courseBlocker(userId, course);
        if (blocker != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, blocker);
        }

        CourseReview review = courseReviews.findByCourseIdAndUserId(courseId, userId).orElseGet(() -> {
            CourseReview r = new CourseReview();
            r.setCourse(course);
            r.setUser(user);
            return r;
        });
        review.setRating(request.rating());
        review.setComment(clean(request.comment()));
        courseReviews.saveAndFlush(review);

        recalculateCourse(courseId);
        return new ReviewResult(courseMine(review), courseSummary(courseId));
    }

    @Transactional
    public RatingSummary deleteMyCourseReview(Long userId, Long courseId) {
        courses.findByIdForUpdate(courseId).orElseThrow(this::notFound);
        CourseReview review = courseReviews.findByCourseIdAndUserId(courseId, userId).orElseThrow(this::notFound);

        courseReviews.delete(review);
        courseReviews.flush();
        recalculateCourse(courseId);
        return courseSummary(courseId);
    }

    // =====================================================================
    // Instructor reviews (the learner's own)
    // =====================================================================

    @Transactional(readOnly = true)
    public ReviewState instructorState(Long userId, Long instructorId) {
        InstructorProfile p = instructors.findById(instructorId).orElseThrow(this::notFound);
        String blocker = instructorBlocker(userId, p);
        MyReview mine = instructorReviews.findByInstructorIdAndUserId(instructorId, userId)
                .map(this::instructorMine).orElse(null);
        return new ReviewState(blocker == null, blocker, mine);
    }

    @Transactional
    public ReviewResult saveInstructorReview(Long userId, Long instructorId, ReviewRequest request) {
        User user = activeUser(userId);
        InstructorProfile p = instructors.findByIdForUpdate(instructorId).orElseThrow(this::notFound);

        String blocker = instructorBlocker(userId, p);
        if (blocker != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, blocker);
        }

        InstructorReview review = instructorReviews.findByInstructorIdAndUserId(instructorId, userId).orElseGet(() -> {
            InstructorReview r = new InstructorReview();
            r.setInstructor(p);
            r.setUser(user);
            return r;
        });
        review.setRating(request.rating());
        review.setComment(clean(request.comment()));
        instructorReviews.saveAndFlush(review);

        recalculateInstructor(instructorId);
        return new ReviewResult(instructorMine(review), instructorSummary(instructorId));
    }

    @Transactional
    public RatingSummary deleteMyInstructorReview(Long userId, Long instructorId) {
        instructors.findByIdForUpdate(instructorId).orElseThrow(this::notFound);
        InstructorReview review = instructorReviews.findByInstructorIdAndUserId(instructorId, userId)
                .orElseThrow(this::notFound);

        instructorReviews.delete(review);
        instructorReviews.flush();
        recalculateInstructor(instructorId);
        return instructorSummary(instructorId);
    }

    // =====================================================================
    // Admin moderation
    // =====================================================================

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
        recalculateCourse(courseId);
    }

     /** Recomputes every average this user's reviews count towards. Call it after their status changes. */
 @Transactional
 public void recalculateForUser(Long userId) {
     // sorted, so two admins acting at once always lock rows in the same order (no deadlocks)
     Set<Long> courseIds = courseReviews.findByUserId(userId).stream()
         .map(r -> r.getCourse().getId())
         .collect(Collectors.toCollection(TreeSet::new));
     for (Long id : courseIds) {
         courses.findByIdForUpdate(id).ifPresent(c -> recalculateCourse(id));
     }

     Set<Long> instructorIds = instructorReviews.findByUserId(userId).stream()
         .map(r -> r.getInstructor().getId())
         .collect(Collectors.toCollection(TreeSet::new));
     for (Long id : instructorIds) {
         instructors.findByIdForUpdate(id).ifPresent(p -> recalculateInstructor(id));
     }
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
        recalculateInstructor(instructorId);
    }

    // =====================================================================
    // Recalculation (public so the demo seeder can use it too)
    // =====================================================================

    public void recalculateCourse(Long courseId) {
        RatingStats s = courseReviews.stats(courseId);
        courses.updateRating(courseId, average(s.getAverage()), s.getTotal() == null ? 0 : s.getTotal().intValue());
    }

    public void recalculateInstructor(Long instructorId) {
        RatingStats s = instructorReviews.stats(instructorId);
        instructors.updateRating(instructorId, average(s.getAverage()),
                s.getTotal() == null ? 0 : s.getTotal().intValue());
    }

    // =====================================================================
    // Rules
    // =====================================================================

    /**
     * Returns null when this user may review the course, otherwise the reason why
     * not.
     */
    private String courseBlocker(Long userId, Course course) {
        if (course.getInstructor().getUser().getId().equals(userId)) {
            return "You cannot review your own course";
        }
        Enrollment enrollment = enrollments
                .findByUserIdAndCourseIdAndStatus(userId, course.getId(), Enrollment.ACTIVE).orElse(null);
        if (enrollment == null) {
            return "Only learners enrolled in this course can review it";
        }
        if (progress.countByEnrollmentIdAndCompletedTrue(enrollment.getId()) == 0) {
            return "Complete at least one lesson before reviewing";
        }
        return null;
    }

    private String instructorBlocker(Long userId, InstructorProfile p) {
        if (!instructorPublic(p)) {
            throw notFound(); // a hidden instructor cannot be reviewed
        }
        if (p.getUser().getId().equals(userId)) {
            return "You cannot review yourself";
        }
        if (!enrollments.existsByUserIdAndCourseInstructorIdAndStatus(userId, p.getId(), Enrollment.ACTIVE)) {
            return "Only learners who took one of this instructor's courses can rate them";
        }
        if (progress.countCompletedForInstructor(userId, p.getId()) == 0) {
            return "Complete at least one lesson of one of their courses before rating";
        }
        return null;
    }

    private boolean coursePublic(Course c) {
        return Course.PUBLISHED.equals(c.getStatus()) && instructorPublic(c.getInstructor());
    }

    private boolean instructorPublic(InstructorProfile p) {
        return InstructorProfile.APPROVED.equals(p.getApplicationStatus())
                && "ACTIVE".equals(p.getUser().getStatus());
    }

    private User activeUser(Long userId) {
        User u = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!"ACTIVE".equals(u.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is not active");
        }
        return u;
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private RatingSummary courseSummary(Long courseId) {
        return summary(courseReviews.stats(courseId), courseReviews.distribution(courseId));
    }

    private RatingSummary instructorSummary(Long instructorId) {
        return summary(instructorReviews.stats(instructorId), instructorReviews.distribution(instructorId));
    }

    private RatingSummary summary(RatingStats stats, List<RatingBucket> buckets) {
        Map<Integer, Integer> byStars = new HashMap<>();
        for (RatingBucket b : buckets) {
            byStars.put(b.getRating(), b.getTotal().intValue());
        }
        List<StarCount> distribution = new ArrayList<>();
        for (int stars = 5; stars >= 1; stars--) {
            distribution.add(new StarCount(stars, byStars.getOrDefault(stars, 0)));
        }
        long total = stats.getTotal() == null ? 0 : stats.getTotal();
        return new RatingSummary(average(stats.getAverage()), (int) total, distribution);
    }

    private BigDecimal average(Double value) {
        return value == null
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private MyReview courseMine(CourseReview r) {
        return new MyReview(r.getId(), r.getRating(), r.getComment(), r.getCreatedAt(), r.getUpdatedAt());
    }

    private MyReview instructorMine(InstructorReview r) {
        return new MyReview(r.getId(), r.getRating(), r.getComment(), r.getCreatedAt(), r.getUpdatedAt());
    }

    /** "Karim Uddin" becomes "Karim U." */
    private String displayName(User u) {
        String[] parts = u.getFullName().trim().split("\\s+");
        if (parts.length == 1)
            return parts[0];
        String lastInitial = new String(Character.toChars(parts[parts.length - 1].codePointAt(0))).toUpperCase();
        return parts[0] + " " + lastInitial + ".";
    }

    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(
                Math.max(0, Math.min(page, 1000)),
                Math.max(1, Math.min(size, MAX_PAGE_SIZE)),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    }

    private <T> PageResponse<T> toPage(Page<T> p) {
        return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    private String clean(String value) {
        if (value == null)
            return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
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
package com.example.elearningbackend.seed;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.learning.infrastructure.persistence.entity.LessonProgress;
import com.example.elearningbackend.modules.learning.infrastructure.persistence.repository.LessonProgressRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository.InstructorProfileRepository;
import com.example.elearningbackend.modules.reviews.application.service.ReviewService;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.entity.CourseReview;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.entity.InstructorReview;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository.CourseReviewRepository;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository.InstructorReviewRepository;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.UserRepository;

/** Demo enrollments and reviews. Runs only with app.seed.demo=true, and only once. */
@Component
@ConditionalOnProperty(name = "app.seed.demo", havingValue = "true")
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class DemoReviewsSeeder implements CommandLineRunner {

    private record CourseRev(String email, String slug, int rating, String comment) {}

    private record InstructorRev(String email, String instructorEmail, int rating, String comment) {}

    private final UserRepository users;
    private final CourseRepository courses;
    private final InstructorProfileRepository instructors;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository progress;
    private final CourseReviewRepository courseReviews;
    private final InstructorReviewRepository instructorReviews;
    private final ReviewService reviewService;
    private final PlatformTransactionManager txManager;

    @Override
    public void run(String... args) {
        new TransactionTemplate(txManager).executeWithoutResult(status -> seed());
    }

    private void seed() {
        if (courseReviews.count() > 0 || instructorReviews.count() > 0) {
            log.info("Demo reviews already exist, skipping.");
            return;
        }
        if (users.findByEmail("karim@demo.test").isEmpty()) {
            log.info("Demo users not found, skipping demo reviews.");
            return;
        }

        List<CourseRev> courseRevs = List.of(
            new CourseRev("karim@demo.test", "java-programming-for-beginners", 5,
                "Clear explanations and good examples. I wrote my first program on day one."),
            new CourseRev("karim@demo.test", "spring-boot-rest-apis-from-scratch", 4,
                "Very practical. I would have liked a bit more on testing."),
            new CourseRev("karim@demo.test", "sql-in-a-weekend", 5,
                "Short, free and genuinely useful. The join pictures finally made it click."),
            new CourseRev("lina@demo.test", "java-programming-for-beginners", 4,
                "Good pace for a beginner. The exercises could be a little harder."),
            new CourseRev("lina@demo.test", "data-analysis-with-python", 5,
                "Real data, real problems. Exactly what I needed for my job."),
            new CourseRev("lina@demo.test", "ui-design-fundamentals", 4, null),
            new CourseRev("omar@demo.test", "java-programming-for-beginners", 5,
                "Best first programming course I have taken."),
            new CourseRev("omar@demo.test", "data-analysis-with-python", 4,
                "Solid content. The cleaning section was my favourite."),
            new CourseRev("omar@demo.test", "spring-boot-rest-apis-from-scratch", 3,
                "Good content but it moves fast. Pause and practise as you go."),
            new CourseRev("omar@demo.test", "ui-design-fundamentals", 5,
                "Changed how I look at every app on my phone."));

        List<InstructorRev> instructorRevs = List.of(
            new InstructorRev("karim@demo.test", "sarah.khan@demo.test", 5, "Patient and very clear."),
            new InstructorRev("karim@demo.test", "rahim.ahmed@demo.test", 4, null),
            new InstructorRev("lina@demo.test", "sarah.khan@demo.test", 4, "Great teacher."),
            new InstructorRev("lina@demo.test", "rahim.ahmed@demo.test", 5,
                "Explains statistics without any jargon."),
            new InstructorRev("lina@demo.test", "nadia.islam@demo.test", 5, "Inspiring and practical."),
            new InstructorRev("omar@demo.test", "nadia.islam@demo.test", 4, null),
            new InstructorRev("omar@demo.test", "sarah.khan@demo.test", 3, "Good, but a little fast for me."));

        Set<Long> touchedCourses = new HashSet<>();
        for (CourseRev r : courseRevs) {
            User user = users.findByEmail(r.email()).orElseThrow();
            Course course = courses.findBySlugAndStatus(r.slug(), Course.PUBLISHED).orElseThrow();
            enroll(user, course);

            CourseReview review = new CourseReview();
            review.setCourse(course);
            review.setUser(user);
            review.setRating(r.rating());
            review.setComment(r.comment());
            courseReviews.save(review);
            touchedCourses.add(course.getId());
        }

        Set<Long> touchedInstructors = new HashSet<>();
        for (InstructorRev r : instructorRevs) {
            User user = users.findByEmail(r.email()).orElseThrow();
            User teacher = users.findByEmail(r.instructorEmail()).orElseThrow();
            InstructorProfile profile = instructors.findByUserId(teacher.getId()).orElseThrow();

            InstructorReview review = new InstructorReview();
            review.setInstructor(profile);
            review.setUser(user);
            review.setRating(r.rating());
            review.setComment(r.comment());
            instructorReviews.save(review);
            touchedInstructors.add(profile.getId());
        }

        courseReviews.flush();
        instructorReviews.flush();
        touchedCourses.forEach(reviewService::recalculateCourse);
        touchedInstructors.forEach(reviewService::recalculateInstructor);
        log.info("Demo enrollments and reviews created.");
    }

    /** Enrolls the user and marks the first lesson complete, so the review rules are satisfied. */
    private void enroll(User user, Course course) {
        if (enrollments.existsByUserIdAndCourseId(user.getId(), course.getId())) {
            return;
        }
        Enrollment e = new Enrollment();
        e.setUser(user);
        e.setCourse(course);
        Lesson first = course.getSections().get(0).getLessons().get(0);
        e.setLastLessonId(first.getId());
        e.setLastAccessedAt(LocalDateTime.now());
        e = enrollments.save(e);

        LessonProgress p = new LessonProgress();
        p.setEnrollmentId(e.getId());
        p.setLessonId(first.getId());
        p.setCompleted(true);
        p.setCompletedAt(LocalDateTime.now());
        progress.save(p);
    }
}
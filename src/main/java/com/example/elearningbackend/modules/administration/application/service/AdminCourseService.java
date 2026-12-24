package com.example.elearningbackend.modules.administration.application.service;

import com.example.elearningbackend.modules.administration.presentation.dto.AdminCourseDtos.*;
import com.example.elearningbackend.common.mail.EmailService;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.storage.application.service.StorageCleanup;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.repository.OrderItemRepository;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminCourseService {

    private static final Set<String> LISTABLE = Set.of(
            Course.SUBMITTED, Course.PUBLISHED, Course.REJECTED, Course.UNPUBLISHED);

    private final CourseRepository courses;
    private final AuditService audit;
    private final EmailService emailService;
    private final StorageCleanup cleanup;
    private final EnrollmentRepository enrollments;
    private final OrderItemRepository orderItems;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Transactional(readOnly = true)
    public List<AdminCourseSummary> list(String status) {
        String wanted = (status == null || status.isBlank()) ? Course.SUBMITTED : status.trim().toUpperCase();
        if (!LISTABLE.contains(wanted)) {
            throw bad("Unknown status");
        }
        return courses.findByStatusOrderBySubmittedAtAsc(wanted).stream()
                .map(AdminCourseSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminCourseDetail get(Long id) {
        return AdminCourseDetail.from(findReviewable(id));
    }

    @Transactional
    public AdminCourseDetail approve(Long adminId, Long id) {
        Course c = findReviewable(id);
        requireStatus(c, Course.SUBMITTED);
        requireNotSelf(adminId, c);

        InstructorProfile instructor = c.getInstructor();
        if (!InstructorProfile.APPROVED.equals(instructor.getApplicationStatus())
                || !"ACTIVE".equals(instructor.getUser().getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The instructor account is not active");
        }

        c.setStatus(Course.PUBLISHED);
        c.setPublishedAt(LocalDateTime.now());
        c.setRejectionReason(null);

        audit.log(adminId, "APPROVE_COURSE", "COURSE", c.getId(), c.getTitle());
        User owner = instructor.getUser();
        emailService.sendAfterCommit(owner.getEmail(), "Your course is published",
                "Hi " + owner.getFullName() + ",\n\n"
                        + "Your course \"" + c.getTitle() + "\" was approved and is now published.\n"
                        + frontendUrl + "/instructor/courses/" + c.getId());
        return AdminCourseDetail.from(c);
    }

    @Transactional
    public AdminCourseDetail reject(Long adminId, Long id, String reason) {
        Course c = findReviewable(id);
        requireStatus(c, Course.SUBMITTED);
        requireNotSelf(adminId, c);

        String cleanReason = cleanReason(reason);
        c.setStatus(Course.REJECTED);
        c.setRejectionReason(cleanReason);

        audit.log(adminId, "REJECT_COURSE", "COURSE", c.getId(), c.getTitle() + ": " + cleanReason);
        User owner = c.getInstructor().getUser();
        emailService.sendAfterCommit(owner.getEmail(), "Your course needs changes",
                "Hi " + owner.getFullName() + ",\n\n"
                        + "Your course \"" + c.getTitle() + "\" could not be published yet.\n\n"
                        + "Reason: " + cleanReason + "\n\n"
                        + "Fix the problems and submit it again: " + frontendUrl + "/instructor/courses/" + c.getId());
        return AdminCourseDetail.from(c);
    }

    @Transactional
    public AdminCourseDetail unpublish(Long adminId, Long id, String reason) {
        Course c = findReviewable(id);
        requireStatus(c, Course.PUBLISHED);

        String cleanReason = cleanReason(reason);
        c.setStatus(Course.UNPUBLISHED);
        c.setRejectionReason(cleanReason);

        audit.log(adminId, "UNPUBLISH_COURSE", "COURSE", c.getId(), c.getTitle() + ": " + cleanReason);
        User owner = c.getInstructor().getUser();
        emailService.sendAfterCommit(owner.getEmail(), "Your course was unpublished",
                "Hi " + owner.getFullName() + ",\n\n"
                        + "Your course \"" + c.getTitle() + "\" was taken offline.\n\n"
                        + "Reason: " + cleanReason + "\n\n"
                        + "You can fix it and submit it again: " + frontendUrl + "/instructor/courses/" + c.getId());
        return AdminCourseDetail.from(c);
    }

    @Transactional
    public void delete(Long adminId, Long id, String reason) {
        Course c = findReviewable(id);
        String cleanReason = cleanReason(reason);

        if (enrollments.existsByCourseId(id) || orderItems.existsByCourseId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This course has orders or learners. Unpublish it instead of deleting it");
        }
        User owner = c.getInstructor().getUser();
        String title = c.getTitle();

        // the files are removed only if the database delete really commits
        if (c.getThumbnailKey() != null) {
            cleanup.deleteAfterCommit(c.getThumbnailKey());
        }
        c.getSections().forEach(s -> s.getLessons().forEach(l -> {
            if (l.getFileKey() != null)
                cleanup.deleteAfterCommit(l.getFileKey());
        }));
        courses.delete(c);

        audit.log(adminId, "DELETE_COURSE", "COURSE", id, title + ": " + cleanReason);
        emailService.sendAfterCommit(owner.getEmail(), "Your course was removed",
                "Hi " + owner.getFullName() + ",\n\n"
                        + "Your course \"" + title + "\" was removed from the platform.\n\n"
                        + "Reason: " + cleanReason);
    }

    // ---------- helpers ----------

    private Course findReviewable(Long id) {
        Course c = courses.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));
        if (Course.DRAFT.equals(c.getStatus())) {
            // drafts are private: admins have no business reading them
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found");
        }
        return c;
    }

    private void requireStatus(Course c, String expected) {
        if (!expected.equals(c.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This course is " + c.getStatus() + ", so this action is not possible");
        }
    }

    private void requireNotSelf(Long adminId, Course c) {
        if (c.getInstructor().getUser().getId().equals(adminId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot review your own course");
        }
    }

    private String cleanReason(String reason) {
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.length() < 10 || trimmed.length() > 1000) {
            throw bad("Please give a reason of 10-1000 characters");
        }
        return trimmed;
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
package com.example.elearningbackend.modules.administration.application.service;

import com.example.elearningbackend.modules.administration.presentation.dto.AdminUserDtos.UserDetail;
import com.example.elearningbackend.modules.administration.presentation.dto.AdminUserDtos.UserRow;
import com.example.elearningbackend.common.pagination.PageResponse;
import com.example.elearningbackend.modules.auth.infrastructure.persistence.repository.RefreshTokenRepository;
import com.example.elearningbackend.modules.auth.infrastructure.persistence.repository.UserTokenRepository;
import com.example.elearningbackend.common.mail.EmailService;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.Qualification;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository.InstructorProfileRepository;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.example.elearningbackend.modules.reviews.application.service.ReviewService;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository.CourseReviewRepository;
import com.example.elearningbackend.modules.reviews.infrastructure.persistence.repository.InstructorReviewRepository;
import com.example.elearningbackend.security.service.BlockedUserRegistry;
import com.example.elearningbackend.modules.storage.application.service.StorageCleanup;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.Role;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.UserRepository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final Set<String> STATUSES = Set.of("ACTIVE", "BANNED", "DELETED");
    private static final Set<String> ROLES = Set.of("LEARNER", "INSTRUCTOR", "ADMIN");
    private static final int MAX_SIZE = 50;

    private final UserRepository users;
    private final InstructorProfileRepository profiles;
    private final RefreshTokenRepository refreshTokens;
    private final UserTokenRepository userTokens;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final PurchaseOrderRepository orders;
    private final CourseReviewRepository courseReviews;
    private final InstructorReviewRepository instructorReviews;
    private final ReviewService reviewService;
    private final AuditService audit;
    private final EmailService emailService;
    private final StorageCleanup cleanup;
    private final BlockedUserRegistry blocked;

    // ---------- reading ----------

    @Transactional(readOnly = true)
    public PageResponse<UserRow> list(String q, String role, String status, int page, int size) {
        String wantedRole = blankToNull(role);
        String wantedStatus = blankToNull(status);
        if (wantedRole != null && !ROLES.contains(wantedRole)) throw bad("Unknown role");
        if (wantedStatus != null && !STATUSES.contains(wantedStatus)) throw bad("Unknown status");

        String text = q == null ? "" : q.trim();
        if (text.length() > 100) text = text.substring(0, 100);
        String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
        boolean hasText = !text.isEmpty();

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (wantedStatus != null) {
                p.add(cb.equal(root.get("status"), wantedStatus));
            } else {
                p.add(cb.notEqual(root.get("status"), "DELETED"));   // deleted accounts only on request
            }
            if (wantedRole != null) {
                Join<User, Role> roleJoin = root.join("roles");
                p.add(cb.equal(roleJoin.get("name"), wantedRole));
            }
            if (hasText) {
                p.add(cb.or(
                    cb.like(cb.lower(root.get("email")), pattern, '\\'),
                    cb.like(cb.lower(root.get("fullName")), pattern, '\\')));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        Page<User> result = users.findAll(spec, PageRequest.of(
            Math.max(0, Math.min(page, 10000)),
            Math.max(1, Math.min(size, MAX_SIZE)),
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));

        return new PageResponse<>(result.getContent().stream().map(UserRow::from).toList(),
            result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public UserDetail get(Long id) {
        return detail(find(id));
    }

    // ---------- account actions ----------

    @Transactional
    public UserDetail ban(Long adminId, Long id, String reason) {
        User u = target(adminId, id);
        if (!"ACTIVE".equals(u.getStatus())) {
            throw conflict("This account is " + u.getStatus());
        }
        String cleanReason = cleanReason(reason);

        u.setStatus("BANNED");
        markChanged(u, adminId, cleanReason);
        users.saveAndFlush(u);

        refreshTokens.revokeAllByUserId(id);
        blockAfterCommit(id);
        reviewService.recalculateForUser(id);

        audit.log(adminId, "BAN_USER", "USER", id, u.getEmail() + ": " + cleanReason);
        emailService.sendAfterCommit(u.getEmail(), "Your account was suspended",
            "Hi " + u.getFullName() + ",\n\n"
          + "Your account on the E-Learning Platform has been suspended.\n\n"
          + "Reason: " + cleanReason + "\n\n"
          + "If you think this is a mistake, please contact support.");
        return detail(u);
    }

    @Transactional
    public UserDetail unban(Long adminId, Long id) {
        User u = target(adminId, id);
        if (!"BANNED".equals(u.getStatus())) {
            throw conflict("This account is " + u.getStatus() + ", not banned");
        }

        u.setStatus("ACTIVE");
        markChanged(u, adminId, null);
        users.saveAndFlush(u);

        unblockAfterCommit(id);
        reviewService.recalculateForUser(id);

        audit.log(adminId, "UNBAN_USER", "USER", id, u.getEmail());
        emailService.sendAfterCommit(u.getEmail(), "Your account is active again",
            "Hi " + u.getFullName() + ",\n\nYour account has been restored. You can log in again.");
        return detail(u);
    }

    @Transactional
    public UserDetail suspendInstructor(Long adminId, Long id, String reason) {
        User u = target(adminId, id);
        InstructorProfile p = profiles.findByUserId(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This user is not an instructor"));
        if (!InstructorProfile.APPROVED.equals(p.getApplicationStatus())) {
            throw conflict("The instructor account is " + p.getApplicationStatus() + ", not approved");
        }
        String cleanReason = cleanReason(reason);

        p.setApplicationStatus(InstructorProfile.SUSPENDED);
        p.setRejectionReason(cleanReason);   // this column also holds the suspension reason
        p.setReviewedAt(LocalDateTime.now());
        p.setReviewedBy(adminId);

        audit.log(adminId, "SUSPEND_INSTRUCTOR", "INSTRUCTOR_PROFILE", p.getId(), u.getEmail() + ": " + cleanReason);
        emailService.sendAfterCommit(u.getEmail(), "Your instructor account was suspended",
            "Hi " + u.getFullName() + ",\n\n"
          + "Your instructor account has been suspended. Your courses are no longer on sale.\n"
          + "Learners who already bought them keep their access.\n\n"
          + "Reason: " + cleanReason + "\n\n"
          + "If you think this is a mistake, please contact support.");
        return detail(u);
    }

    @Transactional
    public UserDetail reinstateInstructor(Long adminId, Long id) {
        User u = target(adminId, id);
        InstructorProfile p = profiles.findByUserId(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This user is not an instructor"));
        if (!InstructorProfile.SUSPENDED.equals(p.getApplicationStatus())) {
            throw conflict("The instructor account is " + p.getApplicationStatus() + ", not suspended");
        }

        p.setApplicationStatus(InstructorProfile.APPROVED);
        p.setRejectionReason(null);
        p.setReviewedAt(LocalDateTime.now());
        p.setReviewedBy(adminId);

        audit.log(adminId, "REINSTATE_INSTRUCTOR", "INSTRUCTOR_PROFILE", p.getId(), u.getEmail());
        emailService.sendAfterCommit(u.getEmail(), "Your instructor account is active again",
            "Hi " + u.getFullName() + ",\n\nYour instructor account has been restored. Your courses are back on sale.");
        return detail(u);
    }

    /** Soft delete: the row stays (orders and enrollments point at it) but all personal data goes. */
    @Transactional
    public UserDetail delete(Long adminId, Long id, String reason) {
        User u = target(adminId, id);
        if ("DELETED".equals(u.getStatus())) {
            throw conflict("This account is already deleted");
        }
        String cleanReason = cleanReason(reason);
        String oldEmail = u.getEmail();
        String oldName = u.getFullName();

        // an instructor's private proof documents and public text are erased
        profiles.findByUserId(id).ifPresent(p -> {
            for (Qualification q : p.getQualifications()) {
                q.getDocuments().forEach(d -> cleanup.deleteAfterCommit(d.getStorageKey()));
                q.getDocuments().clear();
            }
            p.getSocialLinks().clear();
            p.setHeadline(null);
            p.setBio(null);
            p.setExpertise(null);
        });

        if (u.getAvatarKey() != null) {
            cleanup.deleteAfterCommit(u.getAvatarKey());
        }
        u.setEmail("deleted-" + id + "@deleted.invalid");
        u.setFullName("Deleted user");
        u.setPasswordHash(null);
        u.setAvatarKey(null);
        u.setAvatarUrl(null);
        u.setProviderId(null);
        u.setEmailVerified(false);
        u.setStatus("DELETED");
        markChanged(u, adminId, cleanReason);
        users.saveAndFlush(u);

        refreshTokens.revokeAllByUserId(id);
        userTokens.deleteAllByUserId(id);
        blockAfterCommit(id);
        reviewService.recalculateForUser(id);

        audit.log(adminId, "DELETE_USER", "USER", id, oldEmail + " (" + oldName + "): " + cleanReason);
        emailService.sendAfterCommit(oldEmail, "Your account was deleted",
            "Hi " + oldName + ",\n\n"
          + "Your account on the E-Learning Platform has been deleted.\n\n"
          + "Reason: " + cleanReason);
        return detail(u);
    }

    // ---------- helpers ----------

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    /** The user an action is aimed at. Admins cannot act on themselves or on each other. */
    private User target(Long adminId, Long id) {
        User u = find(id);
        if (u.getId().equals(adminId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot do this to your own account");
        }
        if (u.getRoles().stream().anyMatch(r -> r.getName().equals("ADMIN"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin accounts cannot be changed here");
        }
        return u;
    }

    private void markChanged(User u, Long adminId, String reason) {
        u.setStatusReason(reason);
        u.setStatusChangedAt(LocalDateTime.now());
        u.setStatusChangedBy(adminId);
    }

    private UserDetail detail(User u) {
        InstructorProfile p = profiles.findByUserId(u.getId()).orElse(null);
        return new UserDetail(
            UserRow.from(u), u.getStatusReason(), u.getStatusChangedAt(),
            p == null ? null : p.getApplicationStatus(),
            p == null ? null : p.getId(),
            enrollments.countByUserId(u.getId()),
            orders.countByUserIdAndStatus(u.getId(), PurchaseOrder.PAID),
            courses.countByInstructorUserId(u.getId()),
            courseReviews.countByUserId(u.getId()) + instructorReviews.countByUserId(u.getId()));
    }

    // The block list changes only if the database change really commits.
    private void blockAfterCommit(Long id) {
        afterCommit(() -> blocked.block(id));
    }

    private void unblockAfterCommit(Long id) {
        afterCommit(() -> blocked.unblock(id));
    }

    private void afterCommit(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    private String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private String cleanReason(String reason) {
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.length() < 10 || trimmed.length() > 1000) {
            throw bad("Please give a reason of 10-1000 characters");
        }
        return trimmed;
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
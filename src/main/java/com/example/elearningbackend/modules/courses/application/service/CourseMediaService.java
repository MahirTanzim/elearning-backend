package com.example.elearningbackend.modules.courses.application.service;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos.CourseDetail;
import com.example.elearningbackend.modules.storage.application.port.StorageService;
import com.example.elearningbackend.modules.storage.application.service.StorageCleanup;
import com.example.elearningbackend.modules.storage.application.util.ImageChecks;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;

import java.io.IOException;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CourseMediaService {

    private static final long MAX_VIDEO_BYTES = 200L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 20L * 1024 * 1024;
    private static final long MAX_THUMBNAIL_BYTES = 2L * 1024 * 1024;
    private static final int MAX_DURATION_SECONDS = 12 * 60 * 60;

    private final CourseService courseService;
    private final CourseRepository courses;
    private final StorageService storage;
    private final StorageCleanup cleanup;
    private final ImageChecks images;
    private final EnrollmentRepository enrollments; // next to the other fields

    // ---------- lesson files ----------

    @Transactional
    public CourseDetail uploadLessonFile(Long userId, Long lessonId, MultipartFile file, Integer durationSeconds) {
        Lesson lesson = courseService.ownedLesson(userId, lessonId);
        Course course = lesson.getSection().getCourse();
        courseService.requireEditable(course);

        boolean video = "VIDEO".equals(lesson.getType());
        boolean pdf = "PDF".equals(lesson.getType());
        if (!video && !pdf) {
            throw bad("Text lessons do not have a file");
        }

        if (file.isEmpty())
            throw bad("The file is empty");
        long limit = video ? MAX_VIDEO_BYTES : MAX_PDF_BYTES;
        if (file.getSize() > limit) {
            throw bad("File is too large (max " + (limit / (1024 * 1024)) + " MB)");
        }

        byte[] header = readHeader(file, 12);
        String extension;
        String contentType;
        if (video) {
            if (isMp4(header)) {
                extension = "mp4";
                contentType = "video/mp4";
            } else if (isWebm(header)) {
                extension = "webm";
                contentType = "video/webm";
            } else {
                throw bad("This lesson needs an MP4 or WebM video");
            }
        } else {
            if (!isPdf(header))
                throw bad("This lesson needs a PDF file");
            extension = "pdf";
            contentType = "application/pdf";
        }

        String key;
        try (InputStream in = file.getInputStream()) {
            key = storage.store("lesson-files", in, extension);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the file");
        }
        cleanup.deleteIfRolledBack(key);

        String oldKey = lesson.getFileKey();
        lesson.setFileKey(key);
        lesson.setFileName(safeName(file.getOriginalFilename(), extension));
        lesson.setFileContentType(contentType); // our detected type, never the client's claim
        lesson.setFileSizeBytes(file.getSize());
        lesson.setDurationSeconds(video && durationSeconds != null
                && durationSeconds >= 1 && durationSeconds <= MAX_DURATION_SECONDS ? durationSeconds : null);
        if (oldKey != null)
            cleanup.deleteAfterCommit(oldKey);

        return CourseDetail.from(courses.saveAndFlush(course));
    }

    @Transactional
    public CourseDetail removeLessonFile(Long userId, Long lessonId) {
        Lesson lesson = courseService.ownedLesson(userId, lessonId);
        Course course = lesson.getSection().getCourse();
        courseService.requireEditable(course);

        if (lesson.getFileKey() != null) {
            cleanup.deleteAfterCommit(lesson.getFileKey());
            lesson.setFileKey(null);
            lesson.setFileName(null);
            lesson.setFileContentType(null);
            lesson.setFileSizeBytes(null);
            lesson.setDurationSeconds(null);
        }
        return CourseDetail.from(courses.saveAndFlush(course));
    }

    // ---------- thumbnail ----------

    @Transactional
    public CourseDetail uploadThumbnail(Long userId, Long courseId, MultipartFile file) {
        Course course = courseService.ownedCourse(userId, courseId);
        courseService.requireEditable(course);

        if (file.isEmpty())
            throw bad("The file is empty");
        if (file.getSize() > MAX_THUMBNAIL_BYTES)
            throw bad("Image is too large (max 2 MB)");

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the file");
        }

        String extension = images.detectExtension(data);
        if (extension == null)
            throw bad("Only PNG and JPG images are allowed");
        images.requireDimensions(data, 320, 180, 4000, 4000);

        String key = storage.store("thumbnails", data, extension);
        cleanup.deleteIfRolledBack(key);

        String oldKey = course.getThumbnailKey();
        course.setThumbnailKey(key);
        if (oldKey != null)
            cleanup.deleteAfterCommit(oldKey);

        return CourseDetail.from(courses.saveAndFlush(course));
    }

    @Transactional
    public CourseDetail removeThumbnail(Long userId, Long courseId) {
        Course course = courseService.ownedCourse(userId, courseId);
        courseService.requireEditable(course);

        if (course.getThumbnailKey() != null) {
            cleanup.deleteAfterCommit(course.getThumbnailKey());
            course.setThumbnailKey(null);
        }
        return CourseDetail.from(courses.saveAndFlush(course));
    }

    // ---------- helpers ----------

    private byte[] readHeader(MultipartFile file, int length) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(length);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the file");
        }
    }

    private boolean isPdf(byte[] h) {
        return startsWith(h, 0x25, 0x50, 0x44, 0x46, 0x2D); // %PDF-
    }

    private boolean isMp4(byte[] h) {
        return h.length >= 8 && h[4] == 0x66 && h[5] == 0x74 && h[6] == 0x79 && h[7] == 0x70; // "ftyp" at byte 4
    }

    private boolean isWebm(byte[] h) {
        return startsWith(h, 0x1A, 0x45, 0xDF, 0xA3); // EBML header (WebM and MKV)
    }

    private boolean startsWith(byte[] data, int... signature) {
        if (data.length < signature.length)
            return false;
        for (int i = 0; i < signature.length; i++) {
            if ((data[i] & 0xFF) != signature[i])
                return false;
        }
        return true;
    }

    /** The name is only for display and download, but we still clean it. */
    private String safeName(String original, String extension) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (name.length() > 100)
            name = name.substring(name.length() - 100);
        return name.isBlank() ? "file." + extension : name;
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private boolean canView(Long userId, boolean isAdmin, Lesson lesson) {
        Course course = lesson.getSection().getCourse();
        if (isAdmin)
            return true;
        if (course.getInstructor().getUser().getId().equals(userId))
            return true;

        // paid learners keep access even if the course is later unpublished
        if (enrollments.existsByUserIdAndCourseIdAndStatus(userId, course.getId(), Enrollment.ACTIVE)) {
            return true;
        }

        boolean instructorActive = InstructorProfile.APPROVED.equals(course.getInstructor().getApplicationStatus())
                && "ACTIVE".equals(course.getInstructor().getUser().getStatus());
        return lesson.isFreePreview() && Course.PUBLISHED.equals(course.getStatus()) && instructorActive;
    }
}
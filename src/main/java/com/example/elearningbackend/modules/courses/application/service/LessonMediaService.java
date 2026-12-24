package com.example.elearningbackend.modules.courses.application.service;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.LessonRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.security.service.MediaTokenService;
import com.example.elearningbackend.modules.storage.application.port.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class LessonMediaService {

    public record FileLink(String url, int expiresInSeconds, String fileName, String contentType) {
    }

    public record MediaFile(Resource resource, String fileName, String contentType) {
    }

    private final LessonRepository lessons;
    private final StorageService storage;
    private final MediaTokenService tokens;

    @Transactional(readOnly = true)
    public FileLink createLink(Long userId, boolean isAdmin, Long lessonId) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(this::notFound);

        // 404 for "no file" and for "not allowed": we never reveal that a hidden lesson
        // exists
        if (lesson.getFileKey() == null || !canView(userId, isAdmin, lesson)) {
            throw notFound();
        }
        return new FileLink("/api/media/" + tokens.create(lessonId), tokens.ttlSeconds(),
                lesson.getFileName(), lesson.getFileContentType());
    }

    @Transactional(readOnly = true)
    public MediaFile open(String token) {
        Long lessonId = tokens.verify(token);
        Lesson lesson = lessons.findById(lessonId).orElseThrow(this::notFound);
        if (lesson.getFileKey() == null)
            throw notFound();

        return new MediaFile(storage.load(lesson.getFileKey()), lesson.getFileName(), lesson.getFileContentType());
    }

    private boolean canView(Long userId, boolean isAdmin, Lesson lesson) {
        Course course = lesson.getSection().getCourse();
        if (isAdmin)
            return true;
        if (course.getInstructor().getUser().getId().equals(userId))
            return true;

        boolean instructorActive = InstructorProfile.APPROVED.equals(course.getInstructor().getApplicationStatus())
                && "ACTIVE".equals(course.getInstructor().getUser().getStatus());
        if (lesson.isFreePreview() && Course.PUBLISHED.equals(course.getStatus()) && instructorActive) {
            return true;
        }
        // Phase 4: also return true here when this user has bought the course.
        return false;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
    }
}
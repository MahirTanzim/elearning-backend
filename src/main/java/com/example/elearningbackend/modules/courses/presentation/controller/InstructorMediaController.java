package com.example.elearningbackend.modules.courses.presentation.controller;

import com.example.elearningbackend.modules.courses.application.service.CourseMediaService;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos;
import com.example.elearningbackend.modules.courses.presentation.dto.CourseDtos.CourseDetail;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/instructor")
@RequiredArgsConstructor
public class InstructorMediaController {

    private final CourseMediaService service;

    @PostMapping(value = "/lessons/{lessonId}/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDetail uploadLessonFile(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable Long lessonId,
                                         @RequestParam("file") MultipartFile file,
                                         @RequestParam(value = "durationSeconds", required = false) Integer durationSeconds) {
        return service.uploadLessonFile(userId(jwt), lessonId, file, durationSeconds);
    }

    @DeleteMapping("/lessons/{lessonId}/file")
    public CourseDetail removeLessonFile(@AuthenticationPrincipal Jwt jwt, @PathVariable Long lessonId) {
        return service.removeLessonFile(userId(jwt), lessonId);
    }

    @PostMapping(value = "/courses/{courseId}/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDetail uploadThumbnail(@AuthenticationPrincipal Jwt jwt,
                                        @PathVariable Long courseId,
                                        @RequestParam("file") MultipartFile file) {
        return service.uploadThumbnail(userId(jwt), courseId, file);
    }

    @DeleteMapping("/courses/{courseId}/thumbnail")
    public CourseDetail removeThumbnail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.removeThumbnail(userId(jwt), courseId);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

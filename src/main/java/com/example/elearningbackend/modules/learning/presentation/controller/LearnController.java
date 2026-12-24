package com.example.elearningbackend.modules.learning.presentation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.example.elearningbackend.modules.learning.application.service.LearningService;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.CompletedRequest;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.CompletionResponse;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.LearnCourse;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.LessonDetail;
import com.example.elearningbackend.modules.learning.presentation.dto.LearningDtos.PositionRequest;

@RestController
@RequestMapping("/api/learn")
@RequiredArgsConstructor
public class LearnController {

    private final LearningService service;

    @GetMapping("/courses/{courseId}")
    public LearnCourse course(@AuthenticationPrincipal Jwt jwt, @PathVariable Long courseId) {
        return service.getCourse(userId(jwt), courseId);
    }

    @GetMapping("/lessons/{lessonId}")
    public LessonDetail lesson(@AuthenticationPrincipal Jwt jwt, @PathVariable Long lessonId) {
        return service.getLesson(userId(jwt), lessonId);
    }

    @PostMapping("/lessons/{lessonId}/open")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void open(@AuthenticationPrincipal Jwt jwt, @PathVariable Long lessonId) {
        service.open(userId(jwt), lessonId);
    }

    @PutMapping("/lessons/{lessonId}/position")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void position(@AuthenticationPrincipal Jwt jwt, @PathVariable Long lessonId,
                         @Valid @RequestBody PositionRequest request) {
        service.savePosition(userId(jwt), lessonId, request.positionSeconds());
    }

    @PutMapping("/lessons/{lessonId}/completed")
    public CompletionResponse completed(@AuthenticationPrincipal Jwt jwt, @PathVariable Long lessonId,
                                        @Valid @RequestBody CompletedRequest request) {
        return service.setCompleted(userId(jwt), lessonId, request.completed());
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

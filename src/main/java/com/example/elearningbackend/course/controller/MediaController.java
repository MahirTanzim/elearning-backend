package com.example.elearningbackend.course.controller;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.example.elearningbackend.course.service.LessonMediaService;
import com.example.elearningbackend.course.service.LessonMediaService.FileLink;
import com.example.elearningbackend.course.service.LessonMediaService.MediaFile;

@RestController
@RequiredArgsConstructor
public class MediaController {

    private final LessonMediaService service;

    /** Step 1: a logged-in user asks for a temporary link. */
    @GetMapping("/api/lessons/{lessonId}/file-url")
    public LessonMediaService.FileLink fileUrl(@AuthenticationPrincipal Jwt jwt,
                                               Authentication authentication,
                                               @PathVariable Long lessonId) {
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return service.createLink(Long.valueOf(jwt.getSubject()), isAdmin, lessonId);
    }

    /** Step 2: the video tag or browser uses the link. Spring handles Range requests for us. */
    @GetMapping("/api/media/{token}")
    public ResponseEntity<Resource> stream(@PathVariable String token) {
        LessonMediaService.MediaFile file = service.open(token);

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(file.contentType()))
            .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePrivate())
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
            .body(file.resource());
    }
}
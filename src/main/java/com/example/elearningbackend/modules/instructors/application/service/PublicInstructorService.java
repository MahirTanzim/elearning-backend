package com.example.elearningbackend.modules.instructors.application.service;

import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.Qualification;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository.InstructorProfileRepository;
import com.example.elearningbackend.modules.instructors.presentation.dto.PublicInstructorDtos.*;
import com.example.elearningbackend.modules.users.application.util.AvatarUrls;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PublicInstructorService {

        private final InstructorProfileRepository profiles;

        @Transactional(readOnly = true)
        public List<InstructorCard> list() {
                return profiles
                                .findTop50ByApplicationStatusAndUserStatusOrderByReviewedAtDesc(
                                                InstructorProfile.APPROVED, "ACTIVE")
                                .stream()
                                .map(p -> {
                                        User u = p.getUser();
                                        return new InstructorCard(p.getId(), u.getFullName(), AvatarUrls.of(u),
                                                        p.getHeadline(), p.getExpertise(), p.getAvgRating(),
                                                        p.getRatingCount());
                                })
                                .toList();
        }

        @Transactional(readOnly = true)
        public InstructorPage get(Long id) {
                InstructorProfile p = profiles
                                .findByIdAndApplicationStatusAndUserStatus(id, InstructorProfile.APPROVED, "ACTIVE")
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Instructor not found"));

                        User u = p.getUser();
        return new InstructorPage(
            p.getId(),
            u.getFullName(),
            AvatarUrls.of(u),
            p.getHeadline(),
            p.getBio(),
            p.getExpertise(),
            p.getQualifications().stream()
                .filter(Qualification::isVerified)
                .map(q -> new PublicQualification(q.getType(), q.getTitle(), q.getInstitution(),
                    q.getFieldOfStudy(), q.getStartYear(), q.getEndYear()))
                .toList(),
            p.getSocialLinks().stream()
                .map(l -> new PublicSocialLink(l.getPlatform(), l.getUrl()))
                .toList(),
            p.getAvgRating(),
            p.getRatingCount()
        );
        }
}
package com.example.elearningbackend.modules.users.application.service;

import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.UserRepository;
import com.example.elearningbackend.modules.users.presentation.response.UserResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserRepository users;

    public UserResponse findById(Long userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return UserResponse.from(user);
    }

    public List<Long> findInactiveIds() {
        return users.findInactiveIds();
    }
}

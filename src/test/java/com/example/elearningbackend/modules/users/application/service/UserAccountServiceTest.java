package com.example.elearningbackend.modules.users.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.UserRepository;
import com.example.elearningbackend.modules.users.presentation.response.UserResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock
    private UserRepository users;

    @InjectMocks
    private UserAccountService service;

    @Test
    void findByIdReturnsUserResponse() {
        User user = new User();
        user.setId(12L);
        user.setEmail("learner@example.test");
        user.setFullName("Learner");
        user.setStatus("ACTIVE");
        user.setEmailVerified(true);
        when(users.findById(12L)).thenReturn(Optional.of(user));

        UserResponse result = service.findById(12L);

        assertEquals(12L, result.id());
        assertEquals("learner@example.test", result.email());
        assertEquals("Learner", result.fullName());
        verify(users).findById(12L);
    }

    @Test
    void findByIdThrowsUnauthorizedForUnknownUser() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.findById(99L));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }

    @Test
    void findInactiveIdsDelegatesToRepository() {
        when(users.findInactiveIds()).thenReturn(List.of(3L, 7L));

        assertEquals(List.of(3L, 7L), service.findInactiveIds());
        verify(users).findInactiveIds();
    }
}

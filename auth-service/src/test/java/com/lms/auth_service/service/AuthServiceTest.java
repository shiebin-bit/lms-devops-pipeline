package com.lms.auth_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.auth_service.dto.LoginRequest;
import com.lms.auth_service.dto.LoginResponse;
import com.lms.auth_service.entity.User;
import com.lms.auth_service.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginReturnsResponseForValidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setUsername("student");
        request.setPassword("student123");

        User user = new User();
        user.setId(3L);
        user.setUsername("student");
        user.setPassword("student123");
        user.setRole("STUDENT");

        when(userRepository.findByUsernameAndPassword("student", "student123"))
                .thenReturn(Optional.of(user));

        LoginResponse response = authService.login(request);

        assertEquals(3L, response.getUserId());
        assertEquals("STUDENT", response.getRole());
        assertEquals("LOGIN SUCCESS", response.getMessage());
    }

    @Test
    void registerRejectsDuplicateUsername() {
        User user = new User();
        user.setUsername("admin");

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        assertThrows(RuntimeException.class, () -> authService.register(user));
        verify(userRepository).findByUsername("admin");
    }
}

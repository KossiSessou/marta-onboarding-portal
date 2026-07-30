package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.dto.auth.CreateUserRequest;
import com.marta.onboarding.dto.auth.UserResponse;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("createUser: Intern creation generates activation token and sends activation email")
    void testCreateInternUserSuccess() {
        CreateUserRequest request = CreateUserRequest.builder()
            .email("intern.john@marta.com")
            .name("John Intern")
            .role(Role.INTERN)
            .martaId("MARTA100")
            .build();

        when(userRepository.findByEmail("intern.john@marta.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        UserResponse response = userService.createUser(request);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("intern.john@marta.com");
        assertThat(response.getRole()).isEqualTo(Role.INTERN);

        verify(emailService).sendActivationEmail(eq("intern.john@marta.com"), eq("John Intern"), anyString());
    }

    @Test
    @DisplayName("createUser: Staff account creation with password sets password directly")
    void testCreateStaffUserWithPassword() {
        CreateUserRequest request = CreateUserRequest.builder()
            .email("hr.manager@marta.com")
            .name("HR Manager")
            .role(Role.HR)
            .password("password123")
            .build();

        when(userRepository.findByEmail("hr.manager@marta.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("encodedHash123");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        UserResponse response = userService.createUser(request);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("hr.manager@marta.com");
        assertThat(response.getRole()).isEqualTo(Role.HR);

        verify(passwordEncoder).encode("password123");
        verify(emailService, never()).sendActivationEmail(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("createUser: Throws exception when user email already exists")
    void testCreateUserDuplicateEmail() {
        CreateUserRequest request = CreateUserRequest.builder()
            .email("existing@marta.com")
            .name("Existing User")
            .role(Role.INTERN)
            .build();

        User existingUser = User.builder().id(UUID.randomUUID()).email("existing@marta.com").build();
        when(userRepository.findByEmail("existing@marta.com")).thenReturn(Optional.of(existingUser));

        assertThatThrownBy(() -> userService.createUser(request))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("User with email existing@marta.com already exists");

        verify(userRepository, never()).save(any());
        verify(emailService, never()).sendActivationEmail(anyString(), anyString(), anyString());
    }
}

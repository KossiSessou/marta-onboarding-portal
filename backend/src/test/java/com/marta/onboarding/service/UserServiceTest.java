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

    // ── updateUser guards ──────────────────────────────────────────────────

    private User admin(java.util.UUID id, String email, com.marta.onboarding.domain.enums.UserStatus status) {
        return User.builder()
            .id(id).email(email).name("Admin " + email)
            .role(Role.ADMIN).userStatus(status).active(status == com.marta.onboarding.domain.enums.UserStatus.ACTIVE)
            .build();
    }

    @Test
    @DisplayName("An admin cannot change their own role, which would be a one-click lockout")
    void updateUserRejectsSelfRoleChange() {
        java.util.UUID selfId = java.util.UUID.randomUUID();
        User self = admin(selfId, "me@marta.com", com.marta.onboarding.domain.enums.UserStatus.ACTIVE);
        when(userRepository.findById(selfId)).thenReturn(java.util.Optional.of(self));

        var request = new com.marta.onboarding.dto.auth.UpdateUserRequest();
        request.setRole(Role.HR);

        org.assertj.core.api.Assertions
            .assertThatThrownBy(() -> userService.updateUser(selfId, request, selfId))
            .isInstanceOf(com.marta.onboarding.exception.BusinessRuleException.class)
            .hasMessageContaining("your own role");
    }

    @Test
    @DisplayName("An admin cannot disable their own account")
    void updateUserRejectsSelfDisable() {
        java.util.UUID selfId = java.util.UUID.randomUUID();
        User self = admin(selfId, "me@marta.com", com.marta.onboarding.domain.enums.UserStatus.ACTIVE);
        when(userRepository.findById(selfId)).thenReturn(java.util.Optional.of(self));

        var request = new com.marta.onboarding.dto.auth.UpdateUserRequest();
        request.setUserStatus(com.marta.onboarding.domain.enums.UserStatus.DISABLED);

        org.assertj.core.api.Assertions
            .assertThatThrownBy(() -> userService.updateUser(selfId, request, selfId))
            .isInstanceOf(com.marta.onboarding.exception.BusinessRuleException.class)
            .hasMessageContaining("your own account");
    }

    @Test
    @DisplayName("The last active administrator cannot be demoted or disabled")
    void updateUserProtectsLastAdmin() {
        java.util.UUID lastAdminId = java.util.UUID.randomUUID();
        java.util.UUID actingId = java.util.UUID.randomUUID();
        User lastAdmin = admin(lastAdminId, "last@marta.com", com.marta.onboarding.domain.enums.UserStatus.ACTIVE);

        when(userRepository.findById(lastAdminId)).thenReturn(java.util.Optional.of(lastAdmin));
        // Only this one admin exists, so there is nobody left to administer the system.
        when(userRepository.findByRole(Role.ADMIN)).thenReturn(java.util.List.of(lastAdmin));

        var demote = new com.marta.onboarding.dto.auth.UpdateUserRequest();
        demote.setRole(Role.HR);
        org.assertj.core.api.Assertions
            .assertThatThrownBy(() -> userService.updateUser(lastAdminId, demote, actingId))
            .isInstanceOf(com.marta.onboarding.exception.BusinessRuleException.class)
            .hasMessageContaining("last administrator");

        var disable = new com.marta.onboarding.dto.auth.UpdateUserRequest();
        disable.setUserStatus(com.marta.onboarding.domain.enums.UserStatus.DISABLED);
        org.assertj.core.api.Assertions
            .assertThatThrownBy(() -> userService.updateUser(lastAdminId, disable, actingId))
            .isInstanceOf(com.marta.onboarding.exception.BusinessRuleException.class)
            .hasMessageContaining("last administrator");
    }

    @Test
    @DisplayName("Disabling an account revokes any live activation or reset credential")
    void disablingClearsCredentials() {
        java.util.UUID targetId = java.util.UUID.randomUUID();
        User target = User.builder()
            .id(targetId).email("leaver@marta.com").name("Departing Staff")
            .role(Role.HR).userStatus(com.marta.onboarding.domain.enums.UserStatus.ACTIVE).active(true)
            .resetToken("live-token").resetExpiresAt(java.time.Instant.now().plusSeconds(3600))
            .build();

        when(userRepository.findById(targetId)).thenReturn(java.util.Optional.of(target));
        when(userRepository.save(org.mockito.ArgumentMatchers.any(User.class)))
            .thenAnswer(inv -> inv.getArgument(0));

        var request = new com.marta.onboarding.dto.auth.UpdateUserRequest();
        request.setUserStatus(com.marta.onboarding.domain.enums.UserStatus.DISABLED);
        userService.updateUser(targetId, request, java.util.UUID.randomUUID());

        // A closed account must not leave a usable way back in.
        org.assertj.core.api.Assertions.assertThat(target.getResetToken()).isNull();
        org.assertj.core.api.Assertions.assertThat(target.getActivationCode()).isNull();
        org.assertj.core.api.Assertions.assertThat(target.isActive()).isFalse();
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


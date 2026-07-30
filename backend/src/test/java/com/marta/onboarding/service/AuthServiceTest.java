package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import com.marta.onboarding.dto.auth.ActivateRequest;
import com.marta.onboarding.dto.auth.AuthResponse;
import com.marta.onboarding.dto.auth.ForgotPasswordRequest;
import com.marta.onboarding.dto.auth.LoginRequest;
import com.marta.onboarding.dto.auth.ResetPasswordRequest;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    /** §7.1 requires 12+ chars server-side; the old fixture "newPassword123" is fine, short ones are not. */
    private static final String GOOD_PASSWORD = "correct-horse-battery";

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private EmailService emailService;

    @InjectMocks
    private AuthService authService;

    private User invitedUser;
    private String validCode;

    @BeforeEach
    void setUp() {
        validCode = "K7MNP2QR";
        invitedUser = User.builder()
            .id(UUID.randomUUID())
            .email("intern@example.com")
            .name("Jane Doe")
            .role(Role.INTERN)
            .active(false)
            .userStatus(UserStatus.INVITED)
            .activationCode(validCode)
            .activationExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS))
            .passwordHash(null)
            .build();
    }

    private ActivateRequest activateRequest(String token, String password, String confirm) {
        ActivateRequest request = new ActivateRequest();
        request.setToken(token);
        request.setPassword(password);
        request.setConfirmPassword(confirm);
        return request;
    }

    @Test
    @DisplayName("Activate: sets the password, moves INVITED → ACTIVE, and consumes the code")
    void testActivateSuccess() {
        when(userRepository.findByActivationCode(validCode)).thenReturn(Optional.of(invitedUser));
        when(passwordEncoder.encode(GOOD_PASSWORD)).thenReturn("hashedPassword");
        when(jwtUtil.generateToken(any())).thenReturn("mockAccessToken");
        when(jwtUtil.generateRefreshToken(any())).thenReturn("mockRefreshToken");

        AuthResponse response = authService.activate(
            activateRequest(validCode, GOOD_PASSWORD, GOOD_PASSWORD));

        assertThat(response.getAccessToken()).isEqualTo("mockAccessToken");
        assertThat(response.getEmail()).isEqualTo("intern@example.com");
        assertThat(invitedUser.getUserStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(invitedUser.getPasswordHash()).isEqualTo("hashedPassword");

        // Single-use: the code and its expiry are cleared so the link cannot be replayed.
        assertThat(invitedUser.getActivationCode()).isNull();
        assertThat(invitedUser.getActivationExpiresAt()).isNull();

        verify(userRepository).save(invitedUser);
    }

    @Test
    @DisplayName("Activate: an expired code is rejected (§7.1 14-day expiry, previously unchecked)")
    void testActivateExpiredCodeRejected() {
        invitedUser.setActivationExpiresAt(Instant.now().minus(1, ChronoUnit.DAYS));
        when(userRepository.findByActivationCode(validCode)).thenReturn(Optional.of(invitedUser));

        assertThatThrownBy(() -> authService.activate(
                activateRequest(validCode, GOOD_PASSWORD, GOOD_PASSWORD)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("expired");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Activate: an already-active account cannot be re-activated by code")
    void testActivateRejectsAlreadyActiveAccount() {
        // Otherwise a code issued against a live account is a password-overwrite primitive.
        invitedUser.setUserStatus(UserStatus.ACTIVE);
        invitedUser.setPasswordHash("existing");
        when(userRepository.findByActivationCode(validCode)).thenReturn(Optional.of(invitedUser));

        assertThatThrownBy(() -> authService.activate(
                activateRequest(validCode, GOOD_PASSWORD, GOOD_PASSWORD)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("already activated");

        assertThat(invitedUser.getPasswordHash()).isEqualTo("existing");
    }

    @Test
    @DisplayName("Activate: an unknown code is rejected")
    void testActivateInvalidToken() {
        when(userRepository.findByActivationCode("NOPE1234")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.activate(
                activateRequest("NOPE1234", GOOD_PASSWORD, GOOD_PASSWORD)))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Invalid or already-used activation code");
    }

    @Test
    @DisplayName("Activate: mismatched passwords are rejected")
    void testActivatePasswordMismatch() {
        when(userRepository.findByActivationCode(validCode)).thenReturn(Optional.of(invitedUser));

        assertThatThrownBy(() -> authService.activate(
                activateRequest(validCode, GOOD_PASSWORD, "somethingElseEntirely")))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Passwords do not match");
    }

    @Test
    @DisplayName("Activate: a short password is rejected server-side, not only in the browser")
    void testActivateWeakPasswordRejected() {
        when(userRepository.findByActivationCode(validCode)).thenReturn(Optional.of(invitedUser));

        assertThatThrownBy(() -> authService.activate(activateRequest(validCode, "short1", "short1")))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("at least 12 characters");
    }

    @Test
    @DisplayName("Login: an INVITED account is told to activate, not that it is disabled")
    void testLoginUnactivatedAccount() {
        LoginRequest request = new LoginRequest();
        request.setEmail("intern@example.com");
        request.setPassword("anyPassword");

        when(userRepository.findByEmail("intern@example.com")).thenReturn(Optional.of(invitedUser));

        assertThatThrownBy(() -> authService.login(request))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Account not activated");
    }

    @Test
    @DisplayName("Forgot password: writes reset_token and leaves a pending activation untouched")
    void testForgotPasswordDoesNotClobberActivation() {
        User active = User.builder()
            .id(UUID.randomUUID())
            .email("hr@marta.com")
            .name("HR Director")
            .role(Role.HR)
            .active(true)
            .userStatus(UserStatus.ACTIVE)
            .passwordHash("hashed")
            .build();

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("hr@marta.com");
        when(userRepository.findByEmail("hr@marta.com")).thenReturn(Optional.of(active));

        authService.forgotPassword(request);

        // The reset credential lives in its own column now. Previously this wrote
        // activation_token, so the token also worked on /activate and destroyed any pending
        // activation for that account.
        assertThat(active.getResetToken()).isNotBlank();
        assertThat(active.getResetExpiresAt()).isAfter(Instant.now());
        assertThat(active.getActivationCode()).isNull();

        // And it actually sends something — this used to be a bare TODO.
        verify(emailService).sendPasswordResetEmail(eq("hr@marta.com"), eq("HR Director"), anyString());
    }

    @Test
    @DisplayName("Forgot password: unknown address is a silent no-op (no enumeration)")
    void testForgotPasswordUnknownEmailIsSilent() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("nobody@example.com");
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        authService.forgotPassword(request);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    @DisplayName("Reset password: an activation code is not accepted as a reset token")
    void testActivationCodeIsNotAResetToken() {
        // The two flows shared one column and one lookup, so they were interchangeable.
        when(userRepository.findByResetToken(validCode)).thenReturn(Optional.empty());

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken(validCode);
        request.setPassword(GOOD_PASSWORD);
        request.setConfirmPassword(GOOD_PASSWORD);

        assertThatThrownBy(() -> authService.resetPassword(request))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Reset password: an expired reset token is rejected")
    void testResetPasswordExpiredToken() {
        User active = User.builder()
            .id(UUID.randomUUID())
            .email("hr@marta.com")
            .name("HR Director")
            .role(Role.HR)
            .userStatus(UserStatus.ACTIVE)
            .resetToken("deadbeef")
            .resetExpiresAt(Instant.now().minus(2, ChronoUnit.HOURS))
            .build();

        when(userRepository.findByResetToken("deadbeef")).thenReturn(Optional.of(active));

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("deadbeef");
        request.setPassword(GOOD_PASSWORD);
        request.setConfirmPassword(GOOD_PASSWORD);

        assertThatThrownBy(() -> authService.resetPassword(request))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("expired");
    }
}

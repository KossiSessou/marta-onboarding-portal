package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import com.marta.onboarding.dto.auth.*;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.PermissionMatrix;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.security.ActivationCodes;
import com.marta.onboarding.security.JwtUtil;
import com.marta.onboarding.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    @Transactional
    public AuthResponse activate(ActivateRequest request) {
        User user = userRepository.findByActivationCode(request.getToken())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid or already-used activation code"));

        // §7.1: 14-day expiry. There was previously no expiry check at all, so codes were
        // valid forever.
        if (!user.hasUsableActivationCode(Instant.now())) {
            throw new BusinessRuleException(
                "This activation link has expired. Ask HR to send a new one.");
        }

        // Only an invited account may be activated. Without this, a code issued against an
        // existing account could be used to overwrite its password.
        if (user.getUserStatus() != UserStatus.INVITED) {
            throw new BusinessRuleException("This account is already activated. Sign in instead.");
        }

        validatePasswordPair(request.getPassword(), request.getConfirmPassword());

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        // Single-use: consume the code so the link cannot be replayed.
        user.setActivationCode(null);
        user.setActivationExpiresAt(null);
        user.setUserStatus(UserStatus.ACTIVE);
        user.setActive(true);
        userRepository.save(user);

        UserDetailsImpl userDetails = UserDetailsImpl.fromUser(user);
        String accessToken = jwtUtil.generateToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .email(user.getEmail())
            .name(user.getName())
            .role(user.getRole())
            .userId(user.getId().toString())
            .capabilities(buildCapabilities(user.getRole()))
            .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid email or password"));

        if (user.getUserStatus() == UserStatus.INVITED) {
            throw new BusinessRuleException("Account not activated. Check your email for the activation link.");
        }

        if (user.getUserStatus() != UserStatus.ACTIVE || user.getPasswordHash() == null) {
            throw new BusinessRuleException("Account is not active. Contact HR.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Invalid email or password");
        }

        UserDetailsImpl userDetails = UserDetailsImpl.fromUser(user);
        String accessToken = jwtUtil.generateToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .email(user.getEmail())
            .name(user.getName())
            .role(user.getRole())
            .userId(user.getId().toString())
            .capabilities(buildCapabilities(user.getRole()))
            .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse refreshToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BusinessRuleException("Invalid token");
        }

        String token = authHeader.substring(7);

        if (!jwtUtil.isRefreshToken(token)) {
            throw new BusinessRuleException("Token is not a refresh token");
        }

        String email = jwtUtil.extractEmail(token);
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserDetailsImpl userDetails = UserDetailsImpl.fromUser(user);
        String newAccessToken = jwtUtil.generateToken(userDetails);
        String newRefreshToken = jwtUtil.generateRefreshToken(userDetails);

        return AuthResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(newRefreshToken)
            .tokenType("Bearer")
            .email(user.getEmail())
            .name(user.getName())
            .role(user.getRole())
            .userId(user.getId().toString())
            .capabilities(buildCapabilities(user.getRole()))
            .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse me(UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return AuthResponse.builder()
            .email(user.getEmail())
            .name(user.getName())
            .role(user.getRole())
            .userId(user.getId().toString())
            .capabilities(buildCapabilities(user.getRole()))
            .build();
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail()).orElse(null);

        // Always return success regardless, to avoid confirming which addresses exist.
        if (user == null || user.getUserStatus() != UserStatus.ACTIVE) {
            return;
        }

        // Writes reset_token, NOT activation_code. Previously this reused the activation
        // column, so requesting a reset destroyed any pending activation and the resulting
        // token also worked on /activate.
        String token = ActivationCodes.newResetToken();
        user.setResetToken(token);
        user.setResetExpiresAt(Instant.now().plus(ActivationCodes.RESET_TTL));
        userRepository.save(user);

        emailService.sendPasswordResetEmail(user.getEmail(), user.getName(), token);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByResetToken(request.getToken())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid or already-used reset token"));

        if (!user.hasUsableResetToken(Instant.now())) {
            throw new BusinessRuleException("This reset link has expired. Request a new one.");
        }

        validatePasswordPair(request.getPassword(), request.getConfirmPassword());

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setResetToken(null);
        user.setResetExpiresAt(null);
        userRepository.save(user);
    }

    /**
     * §7 "server-authoritative": the activate page enforces minLength=8 in the browser and the
     * server previously enforced nothing at all.
     */
    private void validatePasswordPair(String password, String confirmPassword) {
        if (password == null || !password.equals(confirmPassword)) {
            throw new BusinessRuleException("Passwords do not match");
        }
        if (password.length() < 12) {
            throw new BusinessRuleException("Password must be at least 12 characters");
        }
        if (password.chars().distinct().count() < 5) {
            throw new BusinessRuleException("Password is too repetitive");
        }
    }

    /**
     * The capability set the UI uses to decide what to render, derived from
     * {@link PermissionMatrix}.
     *
     * This was a hand-maintained second copy of §3 and had already drifted from Authorizer in
     * seven places — it advertised WATCH_VIDEO and FORM_SUBMIT to HR (which the server denies),
     * omitted SELECT_DATE handling that §3 grants HR, and gave SERVICE_DESK TASK_UPDATE while
     * the server refused it. Deriving it means the two cannot disagree by construction.
     *
     * Note this is the role-level grant: holding a capability means "may do this to some
     * resource", not "may do this to every resource". Per-resource checks stay server-side.
     */
    private Set<String> buildCapabilities(Role role) {
        return Arrays.stream(Action.values())
            .filter(action -> PermissionMatrix.grants(role, action))
            .map(Enum::name)
            .collect(Collectors.toCollection(java.util.TreeSet::new));
    }
}

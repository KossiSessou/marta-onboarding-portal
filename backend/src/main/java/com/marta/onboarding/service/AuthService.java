package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.dto.auth.*;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.security.JwtUtil;
import com.marta.onboarding.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Transactional
    public void activate(ActivateRequest request) {
        User user = userRepository.findByActivationToken(request.getToken())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid activation token"));

        if (!user.isActive()) {
            throw new BusinessRuleException("Account is not active. Contact HR.");
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessRuleException("Passwords do not match");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setActivationToken(null);
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid email or password"));

        if (!user.isActive()) {
            throw new BusinessRuleException("Account is not active. Contact HR.");
        }

        if (user.getPasswordHash() == null) {
            throw new BusinessRuleException("Account not activated. Check your email for the activation link.");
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
        // Always return success to prevent email enumeration
        if (user != null && user.isActive()) {
            user.setActivationToken(UUID.randomUUID().toString());
            userRepository.save(user);
            // TODO: Send password reset email
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByActivationToken(request.getToken())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid reset token"));

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessRuleException("Passwords do not match");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setActivationToken(null);
        userRepository.save(user);
    }

    /** Build the capability set for a role, mirroring the specs.md §3 matrix. */
    private Set<String> buildCapabilities(Role role) {
        return switch (role) {
            case ADMIN -> Arrays.stream(Action.values()).map(Enum::name).collect(Collectors.toSet());
            case HR -> Set.of(
                "CASE_VIEW_PROGRESS", "CASE_VIEW_DETAIL",
                "CASE_CREATE", "CASE_EDIT", "CASE_COMPLETE",
                "DOCUMENT_UPLOAD", "DOCUMENT_REVIEW", "DOCUMENT_DELETE",
                "FORM_VIEW", "FORM_SUBMIT",
                "WATCH_VIDEO", "SELECT_DATE", "PUBLISH_DATE",
                "TASK_VIEW", "TASK_CREATE", "TASK_UPDATE", "TASK_DELETE",
                "MARK_SETUP", "RECORD_BADGE", "RECORD_DAY_OF",
                "SIGNATURE_CAPTURE_HR",
                "ORIENTATION_SCHEDULE", "ORIENTATION_RECORD",
                "REIMBURSEMENT_APPROVE", "AUDIT_VIEW"
            );
            case POC -> Set.of(
                "CASE_VIEW_PROGRESS", "CASE_VIEW_DETAIL",
                "TASK_VIEW", "TASK_UPDATE", "FORM_VIEW",
                "MARK_PREP"
            );
            case SERVICE_DESK -> Set.of(
                "CASE_VIEW_PROGRESS",
                "TASK_VIEW", "TASK_UPDATE", "FORM_VIEW",
                "MARK_SETUP"
            );
            case INTERN -> Set.of(
                "CASE_VIEW_PROGRESS", "CASE_VIEW_DETAIL",
                "TASK_VIEW", "FORM_VIEW",
                "DOCUMENT_UPLOAD", "FORM_SUBMIT",
                "WATCH_VIDEO", "SELECT_DATE",
                "SIGNATURE_SIGN_AS_INTERN",
                "REIMBURSEMENT_SUBMIT"
            );
            default -> Set.of();
        };
    }
}

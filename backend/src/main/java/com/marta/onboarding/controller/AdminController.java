package com.marta.onboarding.controller;

import com.marta.onboarding.dto.auth.UserResponse;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Administrative operations")
public class AdminController {

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final Authorizer authorizer;

    @GetMapping("/users")
    @Operation(summary = "List all users")
    public ResponseEntity<List<UserResponse>> listUsers() {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.ADMIN);
        List<UserResponse> users = userRepository.findAll().stream()
            .map(u -> UserResponse.builder()
                .id(u.getId())
                .email(u.getEmail())
                .name(u.getName())
                .martaId(u.getMartaId())
                .role(u.getRole())
                .active(u.isActive())
                .build())
            .toList();
        return ResponseEntity.ok(users);
    }

    @PostMapping("/users/{id}/send-activation")
    @Operation(summary = "Send activation email to user")
    public ResponseEntity<Map<String, String>> sendActivation(@PathVariable UUID id) {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.ADMIN);
        User user = userRepository.findById(id).orElseThrow();
        String token = UUID.randomUUID().toString();
        user.setActivationToken(token);
        userRepository.save(user);
        emailService.sendActivationEmail(user.getEmail(), user.getName(), token);
        return ResponseEntity.ok(Map.of("message", "Activation email sent"));
    }

    @GetMapping("/users/interns")
    @Operation(summary = "List all interns")
    public ResponseEntity<List<UserResponse>> listInterns() {
        authorizer.requireRole(com.marta.onboarding.domain.enums.Role.ADMIN,
                              com.marta.onboarding.domain.enums.Role.HR,
                              com.marta.onboarding.domain.enums.Role.POC);
        List<UserResponse> interns = userRepository.findByRole(com.marta.onboarding.domain.enums.Role.INTERN).stream()
            .map(u -> UserResponse.builder()
                .id(u.getId())
                .email(u.getEmail())
                .name(u.getName())
                .martaId(u.getMartaId())
                .role(u.getRole())
                .active(u.isActive())
                .build())
            .toList();
        return ResponseEntity.ok(interns);
    }
}

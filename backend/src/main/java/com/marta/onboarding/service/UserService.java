package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import com.marta.onboarding.dto.auth.CreateUserRequest;
import com.marta.onboarding.dto.auth.UpdateUserRequest;
import com.marta.onboarding.dto.auth.UserResponse;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.security.ActivationCodes;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserResponse> listAllUsers() {
        return userRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsersByRole(Role role) {
        return userRepository.findByRole(role).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new BusinessRuleException("User with email " + request.getEmail() + " already exists");
        }

        User user = User.builder()
            .email(request.getEmail())
            .name(request.getName())
            .martaId(request.getMartaId())
            .role(request.getRole())
            .active(true)
            .build();

        // If an initial password is provided (e.g. staff accounts), set password directly
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            user.setUserStatus(UserStatus.ACTIVE);
        } else {
            // §7.1: INVITED until the intern sets a password via an 8-char, 14-day code.
            String code = ActivationCodes.newActivationCode();
            user.setActivationCode(code);
            user.setActivationExpiresAt(Instant.now().plus(ActivationCodes.ACTIVATION_TTL));
            user.setPasswordHash(null);
            user.setUserStatus(UserStatus.INVITED);
            emailService.sendActivationEmail(user.getEmail(), user.getName(), code);
        }

        User saved = userRepository.save(user);

        return toResponse(saved);
    }

    @Transactional
    public void sendActivationEmail(UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Re-issuing a code against an already-active account would let whoever holds the new
        // code overwrite that account's password.
        if (user.getUserStatus() == UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                user.getName() + " is already activated. Use password reset instead.");
        }

        String code = ActivationCodes.newActivationCode();
        user.setActivationCode(code);
        user.setActivationExpiresAt(Instant.now().plus(ActivationCodes.ACTIVATION_TTL));
        user.setUserStatus(UserStatus.INVITED);
        userRepository.save(user);

        emailService.sendActivationEmail(user.getEmail(), user.getName(), code);
    }

    /**
     * Update an account's name, role, or enabled state.
     *
     * Guards the two ways an admin could lock everyone out or lose the last administrator:
     * self-demotion and disabling yourself.
     */
    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request, UUID actingUserId) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        boolean isSelf = user.getId().equals(actingUserId);

        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName().trim());
        }

        if (request.getRole() != null && request.getRole() != user.getRole()) {
            if (isSelf) {
                throw new BusinessRuleException("You cannot change your own role.");
            }
            if (user.getRole() == Role.ADMIN && countOtherAdmins(user.getId()) == 0) {
                throw new BusinessRuleException(
                    "This is the last administrator. Promote someone else before changing this role.");
            }
            user.setRole(request.getRole());
        }

        if (request.getUserStatus() != null && request.getUserStatus() != user.getUserStatus()) {
            if (request.getUserStatus() == UserStatus.INVITED) {
                throw new BusinessRuleException(
                    "Use resend activation to put an account back into the invited state.");
            }
            if (isSelf && request.getUserStatus() == UserStatus.DISABLED) {
                throw new BusinessRuleException("You cannot disable your own account.");
            }
            if (request.getUserStatus() == UserStatus.DISABLED
                    && user.getRole() == Role.ADMIN && countOtherAdmins(user.getId()) == 0) {
                throw new BusinessRuleException("This is the last administrator and cannot be disabled.");
            }

            user.setUserStatus(request.getUserStatus());
            // Keep the legacy boolean consistent until it is dropped.
            user.setActive(request.getUserStatus() == UserStatus.ACTIVE);

            // A disabled account must not keep a live credential.
            if (request.getUserStatus() == UserStatus.DISABLED) {
                user.setResetToken(null);
                user.setResetExpiresAt(null);
                user.setActivationCode(null);
                user.setActivationExpiresAt(null);
            }
        }

        return toResponse(userRepository.save(user));
    }

    private long countOtherAdmins(UUID excludingId) {
        return userRepository.findByRole(Role.ADMIN).stream()
            .filter(u -> !u.getId().equals(excludingId))
            .filter(u -> u.getUserStatus() == UserStatus.ACTIVE)
            .count();
    }

    private UserResponse toResponse(User u) {
        return UserResponse.builder()
            .id(u.getId())
            .email(u.getEmail())
            .name(u.getName())
            .martaId(u.getMartaId())
            .role(u.getRole())
            .active(u.isActive())
            .userStatus(u.getUserStatus())
            .build();
    }
}

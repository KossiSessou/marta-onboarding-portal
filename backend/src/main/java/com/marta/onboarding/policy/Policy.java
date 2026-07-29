package com.marta.onboarding.policy;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.exception.UnauthorizedException;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class Policy {

    private final UserRepository userRepository;

    public UserDetailsImpl currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new UnauthorizedException("Not authenticated");
        }
        return (UserDetailsImpl) auth.getPrincipal();
    }

    public UUID currentUserId() {
        return currentUser().getId();
    }

    public Role currentRole() {
        return currentUser().getRole();
    }

    public boolean hasRole(Role role) {
        return currentRole() == role;
    }

    public boolean isAdmin() {
        return hasRole(Role.ADMIN);
    }

    public boolean isHr() {
        return hasRole(Role.HR);
    }

    public boolean isServiceDesk() {
        return hasRole(Role.SERVICE_DESK);
    }

    public boolean isPoc() {
        return hasRole(Role.POC);
    }

    public boolean isIntern() {
        return hasRole(Role.INTERN);
    }

    public boolean isManagement() {
        return isHr() || isServiceDesk() || isAdmin();
    }

    public void requireRole(Role... roles) {
        Role current = currentRole();
        for (Role role : roles) {
            if (current == role) return;
        }
        throw new UnauthorizedException("Insufficient permissions. Required: " + java.util.Arrays.toString(roles));
    }

    public void requireManagement() {
        if (!isManagement()) {
            throw new UnauthorizedException("Management access required");
        }
    }

    public void requireIntern() {
        if (!isIntern()) {
            throw new UnauthorizedException("Intern access required");
        }
    }

    public User getUserEntity() {
        return userRepository.findById(currentUserId())
            .orElseThrow(() -> new UnauthorizedException("User not found"));
    }
}

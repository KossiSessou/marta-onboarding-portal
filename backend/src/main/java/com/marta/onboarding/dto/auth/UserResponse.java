package com.marta.onboarding.dto.auth;

import com.marta.onboarding.domain.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class UserResponse {

    private UUID id;
    private String email;
    private String name;
    private String martaId;
    private Role role;
    private boolean active;
    /** §7.1 lifecycle: INVITED / ACTIVE / DISABLED. Prefer this over `active`. */
    private com.marta.onboarding.domain.enums.UserStatus userStatus;
}

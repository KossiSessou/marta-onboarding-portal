package com.marta.onboarding.dto.auth;

import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import lombok.Data;

/**
 * Admin changes to an existing account.
 *
 * User management was create-only, so a departed employee's account could not be closed from the UI
 * and {@code UserStatus.DISABLED} had no path to it at all.
 */
@Data
public class UpdateUserRequest {
    private String name;
    private Role role;
    /** ACTIVE or DISABLED. INVITED is reached by inviting, not by editing. */
    private UserStatus userStatus;
}

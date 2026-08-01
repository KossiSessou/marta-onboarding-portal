package com.marta.onboarding.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Inviting an intern (§1 Stage 1, step 4).
 *
 * A separate type from {@link CreateUserRequest} on purpose, for two reasons.
 *
 * Correctness: CreateUserRequest requires a role, and {@code @Valid} runs during argument
 * resolution — before the controller body. Forcing {@code role = INTERN} inside the method was
 * therefore too late, and every invite failed validation with "Role is required" before reaching
 * that line.
 *
 * Safety: there is no role field here at all, so "an INTERN_INVITE holder cannot create staff" is a
 * property of the type rather than a line of code someone could later move or delete.
 */
@Data
public class InviteInternRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @NotBlank(message = "Name is required")
    private String name;

    private String martaId;
}

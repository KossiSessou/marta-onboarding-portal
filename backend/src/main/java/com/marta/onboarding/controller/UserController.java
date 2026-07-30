package com.marta.onboarding.controller;

import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.dto.auth.CreateUserRequest;
import com.marta.onboarding.dto.auth.UserResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User management and account creation")
public class UserController {

    private final UserService userService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List all users")
    public ResponseEntity<List<UserResponse>> listUsers() {
        authorizer.require(Action.USER_MANAGE);
        return ResponseEntity.ok(userService.listAllUsers());
    }

    /**
     * §3 restricts user management to ADMIN. HR still needs to pick an intern when recording an
     * offer acceptance, so this narrower listing is gated on CASE_CREATE instead: you may
     * enumerate interns because you may open cases for them.
     */
    @GetMapping("/interns")
    @Operation(summary = "List interns, for assigning a case")
    public ResponseEntity<List<UserResponse>> listInterns() {
        authorizer.require(Action.CASE_CREATE);
        return ResponseEntity.ok(userService.listUsersByRole(Role.INTERN));
    }

    /** POC pickers on the case form need this; same grant as creating the case. */
    @GetMapping("/supervisors")
    @Operation(summary = "List POC users, for assigning a supervisor to a case")
    public ResponseEntity<List<UserResponse>> listSupervisors() {
        authorizer.require(Action.CASE_CREATE);
        return ResponseEntity.ok(userService.listUsersByRole(Role.POC));
    }

    /**
     * §1 Stage 1, step 4: "The portal creates the intern's user account in INVITED status and
     * emails an activation link." Role is forced to INTERN here, so holding INTERN_INVITE can
     * never be escalated into creating staff or ADMIN accounts.
     */
    @PostMapping("/interns")
    @Operation(summary = "Invite an intern: create the account and email an activation code")
    public ResponseEntity<UserResponse> inviteIntern(@Valid @RequestBody CreateUserRequest request) {
        authorizer.require(Action.INTERN_INVITE);
        request.setRole(Role.INTERN);
        // No initial password: INVITED accounts set their own via the activation code.
        request.setPassword(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @PostMapping
    @Operation(summary = "Create a new user and send activation email")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        // ADMIN only. This was requireRole(ADMIN, HR) with the role taken straight from the
        // request body, so any HR account could create itself an ADMIN.
        authorizer.require(Action.USER_MANAGE);
        UserResponse response = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/send-activation")
    @Operation(summary = "Resend activation email to user")
    public ResponseEntity<Map<String, String>> sendActivation(@PathVariable UUID id) {
        authorizer.require(Action.USER_MANAGE);
        userService.sendActivationEmail(id);
        return ResponseEntity.ok(Map.of("message", "Activation email sent successfully"));
    }
}

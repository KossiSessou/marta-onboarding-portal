package com.marta.onboarding.security;

import com.marta.onboarding.domain.enums.Role;

public class SecurityUtil {

    private SecurityUtil() {}

    public static boolean hasRole(String authority, Role role) {
        return authority.equals("ROLE_" + role.name());
    }

    public static boolean isIntern(String authority) {
        return hasRole(authority, Role.INTERN);
    }

    public static boolean isHr(String authority) {
        return hasRole(authority, Role.HR);
    }

    public static boolean isServiceDesk(String authority) {
        return hasRole(authority, Role.SERVICE_DESK);
    }

    public static boolean isPoc(String authority) {
        return hasRole(authority, Role.POC);
    }

    public static boolean isAdmin(String authority) {
        return hasRole(authority, Role.ADMIN);
    }

    public static boolean isManagement(String authority) {
        return isHr(authority) || isServiceDesk(authority) || isAdmin(authority);
    }
}

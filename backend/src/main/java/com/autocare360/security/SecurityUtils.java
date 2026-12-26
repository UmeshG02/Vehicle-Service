package com.autocare360.security;

import com.autocare360.enums.Role;
import com.autocare360.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static CustomUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            throw new UnauthorizedException("Authentication required.");
        }
        return details;
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static Role currentRole() {
        return currentUser().getRole();
    }

    public static boolean isAdmin() {
        return currentRole() == Role.ADMIN;
    }

    public static boolean isAdvisorOrAdmin() {
        Role r = currentRole();
        return r == Role.SERVICE_ADVISOR || r == Role.ADMIN;
    }

    public static boolean isStaff() {
        Role r = currentRole();
        return r == Role.SERVICE_ADVISOR || r == Role.MECHANIC || r == Role.ADMIN;
    }
}

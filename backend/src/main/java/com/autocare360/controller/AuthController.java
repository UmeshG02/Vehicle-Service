package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.AuthDtos.*;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration, login, token rotation, logout, and password management")
public class AuthController {

    private static final String REFRESH_COOKIE = "autocare_refresh";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Issue a fresh double-submit CSRF token cookie for cookie-authenticated auth endpoints")
    public ResponseEntity<ApiResponse<Map<String, String>>> csrf(HttpServletResponse response) {
        String token = writeCsrfCookie(response);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("csrfToken", token)));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new customer account (privileged roles are disallowed)")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest req,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        AuthService.TokenBundle bundle = authService.registerCustomer(req, request.getHeader("User-Agent"));
        writeRefreshCookie(response, bundle.rawRefreshToken());
        writeCsrfCookie(response);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account registered successfully.", bundle.authResponse()));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password; issues in-memory JWT and HttpOnly refresh cookie")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest req,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String clientIp = extractClientIp(request);
        AuthService.TokenBundle bundle = authService.login(req, clientIp, request.getHeader("User-Agent"));
        writeRefreshCookie(response, bundle.rawRefreshToken());
        writeCsrfCookie(response);
        return ResponseEntity.ok(ApiResponse.ok("Login successful.", bundle.authResponse()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token cookie and issue a new access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String refreshCookie = readCookie(request, REFRESH_COOKIE);
        if (refreshCookie != null && !refreshCookie.isBlank()) {
            verifyCsrfIfPresent(request);
        }
        AuthService.TokenBundle bundle = authService.refresh(refreshCookie, request.getHeader("User-Agent"));
        writeRefreshCookie(response, bundle.rawRefreshToken());
        return ResponseEntity.ok(ApiResponse.ok("Session refreshed.", bundle.authResponse()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token and clear authentication cookies")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String refreshCookie = readCookie(request, REFRESH_COOKIE);
        if (refreshCookie != null && !refreshCookie.isBlank()) {
            verifyCsrfIfPresent(request);
        }
        Long uid = null;
        try {
            uid = SecurityUtils.currentUserId();
        } catch (Exception ignored) {}
        authService.logout(refreshCookie, uid);
        clearRefreshCookie(response);
        return ResponseEntity.ok(ApiResponse.message("Logged out successfully."));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user profile")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(authService.getProfile(SecurityUtils.currentUserId())));
    }

    @PatchMapping("/change-password")
    @Operation(summary = "Change password and revoke existing refresh tokens")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest req,
            HttpServletResponse response
    ) {
        authService.changePassword(SecurityUtils.currentUserId(), req);
        clearRefreshCookie(response);
        return ResponseEntity.ok(ApiResponse.message("Password updated. Please sign in again."));
    }

    private void verifyCsrfIfPresent(HttpServletRequest request) {
        String cookieToken = readCookie(request, CSRF_COOKIE);
        String headerToken = request.getHeader(CSRF_HEADER);
        String requestedWith = request.getHeader("X-Requested-With");
        // Allow trusted X-Requested-With only if CSRF cookie is absent (e.g. non-browser CLI),
        // otherwise require exact double-submit token match.
        if (cookieToken != null && !cookieToken.isBlank()) {
            if (headerToken == null || !cookieToken.equals(headerToken)) {
                throw new ForbiddenException("Invalid or missing CSRF token.");
            }
        } else if (requestedWith == null) {
            throw new ForbiddenException("CSRF protection check failed.");
        }
    }

    private void writeRefreshCookie(HttpServletResponse response, String rawToken) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, rawToken)
                .httpOnly(true)
                .secure(authService.isCookieSecure())
                .sameSite(authService.cookieSameSite())
                .path("/api/v1/auth")
                .maxAge(authService.refreshMaxAgeSeconds())
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(authService.isCookieSecure())
                .sameSite(authService.cookieSameSite())
                .path("/api/v1/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String writeCsrfCookie(HttpServletResponse response) {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        ResponseCookie cookie = ResponseCookie.from(CSRF_COOKIE, token)
                .httpOnly(false)
                .secure(authService.isCookieSecure())
                .sameSite(authService.cookieSameSite())
                .path("/")
                .maxAge(authService.refreshMaxAgeSeconds())
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return token;
    }

    private String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (Cookie c : request.getCookies()) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

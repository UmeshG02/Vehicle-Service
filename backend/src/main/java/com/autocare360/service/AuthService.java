package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.AuthDtos.*;
import com.autocare360.entity.MechanicProfile;
import com.autocare360.entity.RefreshToken;
import com.autocare360.entity.User;
import com.autocare360.enums.Role;
import com.autocare360.exception.*;
import com.autocare360.repository.MechanicProfileRepository;
import com.autocare360.repository.RefreshTokenRepository;
import com.autocare360.repository.UserRepository;
import com.autocare360.security.JwtService;
import com.autocare360.security.LoginRateLimiter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter rateLimiter;
    private final AuditService auditService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            MechanicProfileRepository mechanicProfileRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginRateLimiter rateLimiter,
            AuditService auditService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimiter = rateLimiter;
        this.auditService = auditService;
        this.mapper = mapper;
        this.properties = properties;
    }

    public record TokenBundle(AuthResponse authResponse, String rawRefreshToken) {}

    @Transactional
    public TokenBundle registerCustomer(RegisterRequest req, String deviceInfo) {
        if (!req.password().equals(req.confirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match.");
        }
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setMobileNumber(req.mobileNumber().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        // Customers can never self-register with a privileged role.
        user.setRole(Role.CUSTOMER);
        user.setActive(true);
        user.setTermsAccepted(true);
        user.setTermsAcceptedAt(Instant.now());
        user = userRepository.save(user);

        auditService.log(user.getId(), user.getEmail(), "CUSTOMER_REGISTERED", "USER", user.getId(),
                "New customer registered: " + user.getEmail());

        return issueTokens(user, deviceInfo);
    }

    @Transactional
    public TokenBundle login(LoginRequest req, String clientIp, String deviceInfo) {
        String normalizedEmail = req.email().trim().toLowerCase();
        String rateKey = clientIp + "|" + normalizedEmail;
        rateLimiter.checkAllowed(rateKey);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            rateLimiter.recordFailure(rateKey);
            throw new UnauthorizedException("Invalid email or password.");
        }
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been deactivated. Contact an administrator.");
        }
        if (req.expectedRole() != null && user.getRole() != req.expectedRole()) {
            rateLimiter.recordFailure(rateKey);
            throw new ForbiddenException(
                    "This account does not belong to the " + req.expectedRole().name().replace('_', ' ')
                            + " portal. Please sign in through the correct role tab.");
        }

        rateLimiter.reset(rateKey);
        return issueTokens(user, deviceInfo);
    }

    @Transactional
    public TokenBundle refresh(String rawRefreshToken, String deviceInfo) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token missing. Please sign in again.");
        }
        String hash = jwtService.hashToken(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            // Reuse detection: revoke all active sessions for safety if a revoked token is replayed.
            if (existing.isRevoked()) {
                refreshTokenRepository.revokeAllForUser(existing.getUser().getId(), Instant.now());
            }
            throw new UnauthorizedException("Refresh token expired or revoked. Please sign in again.");
        }

        User user = existing.getUser();
        if (!user.isActive()) {
            existing.setRevoked(true);
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
            throw new ForbiddenException("This account has been deactivated.");
        }

        // Rotate refresh token
        String newRaw = jwtService.generateOpaqueRefreshToken();
        String newHash = jwtService.hashToken(newRaw);
        existing.setRevoked(true);
        existing.setRevokedAt(Instant.now());
        existing.setReplacedByHash(newHash);
        refreshTokenRepository.save(existing);

        RefreshToken next = new RefreshToken();
        next.setUser(user);
        next.setTokenHash(newHash);
        next.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        next.setDeviceInfo(truncate(deviceInfo, 250));
        refreshTokenRepository.save(next);

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        MechanicProfile mp = mechanicProfileRepository.findByUserId(user.getId()).orElse(null);
        return new TokenBundle(
                new AuthResponse(accessToken, jwtService.getAccessExpirationMs(), mapper.toUserResponse(user, mp)),
                newRaw
        );
    }

    @Transactional
    public void logout(String rawRefreshToken, Long currentUserId) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String hash = jwtService.hashToken(rawRefreshToken);
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                if (!rt.isRevoked()) {
                    rt.setRevoked(true);
                    rt.setRevokedAt(Instant.now());
                    refreshTokenRepository.save(rt);
                }
            });
        } else if (currentUserId != null) {
            refreshTokenRepository.revokeAllForUser(currentUserId, Instant.now());
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        MechanicProfile mp = mechanicProfileRepository.findByUserId(userId).orElse(null);
        return mapper.toUserResponse(u, mp);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setFullName(req.fullName().trim());
        u.setMobileNumber(req.mobileNumber().trim());
        u.setAddress(req.address() != null ? req.address().trim() : null);
        userRepository.save(u);
        MechanicProfile mp = mechanicProfileRepository.findByUserId(userId).orElse(null);
        return mapper.toUserResponse(u, mp);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new BadRequestException("New password and confirm password do not match.");
        }
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(u);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
        auditService.log(userId, u.getEmail(), "PASSWORD_CHANGED", "USER", userId, "User changed password.");
    }

    @Transactional
    public UserResponse createStaff(Long actorId, String actorEmail, CreateStaffRequest req) {
        if (req.role() != Role.SERVICE_ADVISOR && req.role() != Role.MECHANIC && req.role() != Role.ADMIN) {
            throw new BadRequestException("Staff role must be SERVICE_ADVISOR, MECHANIC, or ADMIN.");
        }
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(normalizedEmail);
        u.setMobileNumber(req.mobileNumber().trim());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRole(req.role());
        u.setActive(true);
        u.setTermsAccepted(true);
        u.setTermsAcceptedAt(Instant.now());
        u.setAddress(req.address());
        u = userRepository.save(u);

        MechanicProfile mp = null;
        if (req.role() == Role.MECHANIC) {
            if (req.specialization() == null) {
                throw new BadRequestException("Specialization is required for mechanic accounts.");
            }
            String empId = (req.employeeId() == null || req.employeeId().isBlank())
                    ? "MEC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
                    : req.employeeId().trim().toUpperCase();
            if (mechanicProfileRepository.existsByEmployeeId(empId)) {
                throw new ConflictException("Employee ID already exists: " + empId);
            }
            mp = new MechanicProfile();
            mp.setUser(u);
            mp.setEmployeeId(empId);
            mp.setSpecialization(req.specialization());
            mp.setExperienceYears(req.experienceYears() != null ? Math.max(0, req.experienceYears()) : 0);
            mp.setMaxActiveJobs(req.maxActiveJobs() != null ? Math.max(1, req.maxActiveJobs()) : 4);
            mp.setAvailable(true);
            mp = mechanicProfileRepository.save(mp);
        }

        auditService.log(actorId, actorEmail, "STAFF_CREATED", "USER", u.getId(),
                "Created staff account " + u.getEmail() + " with role " + u.getRole());

        return mapper.toUserResponse(u, mp);
    }

    @Transactional
    public UserResponse updateUserStatus(Long actorId, String actorEmail, Long targetUserId, boolean active) {
        if (actorId.equals(targetUserId) && !active) {
            throw new BadRequestException("Administrators cannot deactivate their own account.");
        }
        User u = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setActive(active);
        userRepository.save(u);
        if (!active) {
            refreshTokenRepository.revokeAllForUser(targetUserId, Instant.now());
        }
        auditService.log(actorId, actorEmail, active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "USER",
                targetUserId, "Updated active=" + active + " for " + u.getEmail());
        MechanicProfile mp = mechanicProfileRepository.findByUserId(targetUserId).orElse(null);
        return mapper.toUserResponse(u, mp);
    }

    private TokenBundle issueTokens(User user, String deviceInfo) {
        String rawRefresh = jwtService.generateOpaqueRefreshToken();
        String hash = jwtService.hashToken(rawRefresh);

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(hash);
        rt.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        rt.setDeviceInfo(truncate(deviceInfo, 250));
        refreshTokenRepository.save(rt);

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        MechanicProfile mp = mechanicProfileRepository.findByUserId(user.getId()).orElse(null);
        return new TokenBundle(
                new AuthResponse(accessToken, jwtService.getAccessExpirationMs(), mapper.toUserResponse(user, mp)),
                rawRefresh
        );
    }

    public boolean isCookieSecure() {
        return properties.getJwt().isCookieSecure();
    }

    public String cookieSameSite() {
        return properties.getJwt().getCookieSameSite();
    }

    public long refreshMaxAgeSeconds() {
        return jwtService.getRefreshExpirationMs() / 1000L;
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}

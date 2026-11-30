package com.example.college.cmts.service;

import com.example.college.cmts.dto.AuthDtos.*;
import com.example.college.cmts.entity.RefreshToken;
import com.example.college.cmts.entity.Role;
import com.example.college.cmts.entity.User;
import com.example.college.cmts.repository.RefreshTokenRepository;
import com.example.college.cmts.repository.RoleRepository;
import com.example.college.cmts.repository.UserRepository;
import com.example.college.cmts.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 15;
    private static final Set<String> ALLOWED_ROLES = Set.of(
        "ROLE_STUDENT",
        "ROLE_FACULTY",
        "ROLE_DRIVER",
        "ROLE_COORDINATOR",
        "ROLE_DEPT_HEAD"
    );

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        @Value("${app.jwt.access-token-expiration-ms:900000}") long accessTokenExpirationMs,
        @Value("${app.jwt.refresh-token-expiration-days:14}") long refreshTokenExpirationDays
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationDays = refreshTokenExpirationDays;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email and password are required");
        }

        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is disabled");
        }

        LocalDateTime now = LocalDateTime.now();
        if (Boolean.TRUE.equals(user.getAccountLocked())
            || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now))) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "Account is temporarily locked due to failed logins");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setAccountLocked(true);
                user.setLockedUntil(now.plusMinutes(LOCK_DURATION_MINUTES));
            }
            userRepository.save(user);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        // Successful login: reset lock counters and record timestamp
        user.setFailedLoginAttempts(0);
        user.setAccountLocked(false);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepository.save(user);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        if (request == null || isBlank(request.refreshToken())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refresh token is required");
        }

        String hash = sha256Hex(request.refreshToken().trim());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (Boolean.TRUE.equals(stored.getRevoked()) || stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired or revoked");
        }

        // Rotate: revoke old refresh token so it cannot be replayed
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = stored.getUser();
        if (!Boolean.TRUE.equals(user.getEnabled()) || Boolean.TRUE.equals(user.getAccountLocked())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User account is inactive or locked");
        }

        return issueTokens(user);
    }

    @Transactional
    public void logout(RefreshRequest request, User currentUser) {
        if (request != null && !isBlank(request.refreshToken())) {
            String hash = sha256Hex(request.refreshToken().trim());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
        }

        if (currentUser != null) {
            int nextVer = (currentUser.getTokenVersion() == null ? 0 : currentUser.getTokenVersion()) + 1;
            currentUser.setTokenVersion(nextVer);
            userRepository.save(currentUser);
        }
    }

    @Transactional
    public UserProfileResponse registerUser(RegisterUserRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password()) || isBlank(request.roleCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email, password, and roleCode are required");
        }

        String roleCode = request.roleCode().trim().toUpperCase();
        if (!ALLOWED_ROLES.contains(roleCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported role: " + roleCode);
        }

        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        Role role = roleRepository.findByCode(roleCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role not found in database: " + roleCode));

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setDriverId(request.driverId());
        user.setEnabled(true);
        user.setAccountLocked(false);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);

        User saved = userRepository.save(user);
        return toProfile(saved);
    }

    public UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getEmail(),
            user.getRole().getCode(),
            user.getRole().getName(),
            user.getDriverId()
        );
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);

        byte[] randomBytes = new byte[48];
        secureRandom.nextBytes(randomBytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(sha256Hex(rawRefreshToken));
        refreshEntity.setExpiresAt(LocalDateTime.now().plusDays(refreshTokenExpirationDays));
        refreshEntity.setRevoked(false);
        refreshTokenRepository.save(refreshEntity);

        return new AuthResponse(
            accessToken,
            rawRefreshToken,
            "Bearer",
            accessTokenExpirationMs,
            toProfile(user)
        );
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
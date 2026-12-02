package com.example.college.cmts.config;

import com.example.college.cmts.entity.Role;
import com.example.college.cmts.entity.User;
import com.example.college.cmts.repository.RefreshTokenRepository;
import com.example.college.cmts.repository.RoleRepository;
import com.example.college.cmts.repository.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CoordinatorAccountBootstrap implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(CoordinatorAccountBootstrap.class);
    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapEmail;
    private final String bootstrapPassword;
    private final String resetEmail;
    private final String resetPassword;

    public CoordinatorAccountBootstrap(
        UserRepository userRepository,
        RoleRepository roleRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder,
        @Value("${CTMS_BOOTSTRAP_ADMIN_EMAIL:}") String bootstrapEmail,
        @Value("${CTMS_BOOTSTRAP_ADMIN_PASSWORD:}") String bootstrapPassword,
        @Value("${CTMS_RESET_COORDINATOR_EMAIL:}") String resetEmail,
        @Value("${CTMS_RESET_COORDINATOR_PASSWORD:}") String resetPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapEmail = bootstrapEmail;
        this.bootstrapPassword = bootstrapPassword;
        this.resetEmail = resetEmail;
        this.resetPassword = resetPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean bootstrapConfigured = credentialsConfigured(
            bootstrapEmail,
            bootstrapPassword,
            "CTMS_BOOTSTRAP_ADMIN_EMAIL",
            "CTMS_BOOTSTRAP_ADMIN_PASSWORD"
        );
        boolean resetConfigured = credentialsConfigured(
            resetEmail,
            resetPassword,
            "CTMS_RESET_COORDINATOR_EMAIL",
            "CTMS_RESET_COORDINATOR_PASSWORD"
        );
        if (bootstrapConfigured && resetConfigured) {
            throw new IllegalStateException(
                "Configure either coordinator bootstrap or coordinator reset, not both."
            );
        }

        if (resetConfigured) {
            resetCoordinatorPassword();
            return;
        }

        if (!bootstrapConfigured) {
            logger.info("Coordinator account bootstrap is not configured.");
            return;
        }

        validatePassword(bootstrapPassword, "CTMS bootstrap password");

        if (userRepository.count() > 0) {
            logger.info("Coordinator account bootstrap skipped because user accounts already exist.");
            return;
        }

        Role coordinatorRole = roleRepository.findByCode("ROLE_COORDINATOR")
            .orElseThrow(() -> new IllegalStateException("ROLE_COORDINATOR is missing from the database."));

        User coordinator = new User();
        coordinator.setEmail(normalizeEmail(bootstrapEmail));
        coordinator.setPasswordHash(passwordEncoder.encode(bootstrapPassword));
        coordinator.setRole(coordinatorRole);
        coordinator.setEnabled(true);
        coordinator.setAccountLocked(false);
        coordinator.setTokenVersion(0);
        coordinator.setFailedLoginAttempts(0);
        userRepository.save(coordinator);

        logger.info("Created the initial coordinator account. Remove bootstrap environment variables.");
    }

    private void resetCoordinatorPassword() {
        validatePassword(resetPassword, "CTMS coordinator reset password");
        User coordinator = userRepository.findByEmailIgnoreCase(normalizeEmail(resetEmail))
            .orElseThrow(() -> new IllegalStateException(
                "The configured coordinator account for password reset was not found."
            ));

        if (!"ROLE_COORDINATOR".equals(coordinator.getRole().getCode())) {
            throw new IllegalStateException("The configured password-reset account is not a coordinator.");
        }

        coordinator.setPasswordHash(passwordEncoder.encode(resetPassword));
        coordinator.setAccountLocked(false);
        coordinator.setLockedUntil(null);
        coordinator.setFailedLoginAttempts(0);
        coordinator.setTokenVersion(
            coordinator.getTokenVersion() == null ? 1 : coordinator.getTokenVersion() + 1
        );
        refreshTokenRepository.deleteByUserId(coordinator.getId());
        userRepository.save(coordinator);

        logger.info("Reset the coordinator password and revoked existing sessions. Remove reset environment variables.");
    }

    private static boolean credentialsConfigured(
        String email,
        String password,
        String emailVariable,
        String passwordVariable
    ) {
        boolean hasEmail = hasText(email);
        boolean hasPassword = hasText(password);
        if (hasEmail != hasPassword) {
            throw new IllegalStateException(
                "Set both " + emailVariable + " and " + passwordVariable + ", or leave both unset."
            );
        }
        return hasEmail;
    }

    private static void validatePassword(String password, String description) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(description + " must be at least 12 characters.");
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

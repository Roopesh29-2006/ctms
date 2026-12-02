package com.example.college.cmts.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.college.cmts.entity.Role;
import com.example.college.cmts.entity.User;
import com.example.college.cmts.repository.RefreshTokenRepository;
import com.example.college.cmts.repository.RoleRepository;
import com.example.college.cmts.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

class CoordinatorAccountBootstrapTest {

    @Test
    void createsCoordinatorOnlyWhenDatabaseHasNoUsers() throws Exception {
        UserRepository userRepository = mock(UserRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        Role coordinatorRole = mock(Role.class);
        String password = "secure-initial-password";
        when(userRepository.count()).thenReturn(0L);
        when(roleRepository.findByCode("ROLE_COORDINATOR")).thenReturn(Optional.of(coordinatorRole));
        when(passwordEncoder.encode(password)).thenReturn("encoded-password");

        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            userRepository,
            roleRepository,
            mock(RefreshTokenRepository.class),
            passwordEncoder,
            "  Coordinator@Example.com ",
            password,
            "",
            ""
        );
        bootstrap.run(mock(ApplicationArguments.class));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User createdUser = userCaptor.getValue();
        assertEquals("coordinator@example.com", createdUser.getEmail());
        assertEquals("encoded-password", createdUser.getPasswordHash());
        assertEquals(coordinatorRole, createdUser.getRole());
        assertTrue(createdUser.getEnabled());
    }

    @Test
    void skipsBootstrapWhenUsersAlreadyExist() throws Exception {
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.count()).thenReturn(1L);
        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            userRepository,
            mock(RoleRepository.class),
            mock(RefreshTokenRepository.class),
            mock(PasswordEncoder.class),
            "coordinator@example.com",
            "secure-initial-password",
            "",
            ""
        );

        bootstrap.run(mock(ApplicationArguments.class));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void rejectsPartiallyConfiguredCredentials() {
        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            mock(UserRepository.class),
            mock(RoleRepository.class),
            mock(RefreshTokenRepository.class),
            mock(PasswordEncoder.class),
            "coordinator@example.com",
            "",
            "",
            ""
        );

        IllegalStateException error = assertThrows(
            IllegalStateException.class,
            () -> bootstrap.run(mock(ApplicationArguments.class))
        );
        assertEquals(
            "Set both CTMS_BOOTSTRAP_ADMIN_EMAIL and CTMS_BOOTSTRAP_ADMIN_PASSWORD, or leave both unset.",
            error.getMessage()
        );
    }

    @Test
    void rejectsShortBootstrapPasswords() {
        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            mock(UserRepository.class),
            mock(RoleRepository.class),
            mock(RefreshTokenRepository.class),
            mock(PasswordEncoder.class),
            "coordinator@example.com",
            "too-short",
            "",
            ""
        );

        IllegalStateException error = assertThrows(
            IllegalStateException.class,
            () -> bootstrap.run(mock(ApplicationArguments.class))
        );
        assertEquals("CTMS bootstrap password must be at least 12 characters.", error.getMessage());
    }

    @Test
    void resetsOnlyTheNamedCoordinatorPasswordAndInvalidatesSessions() throws Exception {
        UserRepository userRepository = mock(UserRepository.class);
        RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        User coordinator = mock(User.class);
        Role coordinatorRole = mock(Role.class);
        String password = "secure-reset-password";
        when(userRepository.findByEmailIgnoreCase("coordinator@example.com")).thenReturn(Optional.of(coordinator));
        when(coordinator.getRole()).thenReturn(coordinatorRole);
        when(coordinatorRole.getCode()).thenReturn("ROLE_COORDINATOR");
        when(coordinator.getId()).thenReturn(41L);
        when(coordinator.getTokenVersion()).thenReturn(7);
        when(passwordEncoder.encode(password)).thenReturn("encoded-reset-password");

        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            userRepository,
            mock(RoleRepository.class),
            refreshTokenRepository,
            passwordEncoder,
            "",
            "",
            " Coordinator@Example.com ",
            password
        );
        bootstrap.run(mock(ApplicationArguments.class));

        verify(coordinator).setPasswordHash("encoded-reset-password");
        verify(coordinator).setAccountLocked(false);
        verify(coordinator).setLockedUntil(null);
        verify(coordinator).setFailedLoginAttempts(0);
        verify(coordinator).setTokenVersion(8);
        verify(refreshTokenRepository).deleteByUserId(41L);
        verify(userRepository).save(coordinator);
    }

    @Test
    void refusesToResetANonCoordinatorAccount() {
        UserRepository userRepository = mock(UserRepository.class);
        User user = mock(User.class);
        Role role = mock(Role.class);
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(user.getRole()).thenReturn(role);
        when(role.getCode()).thenReturn("ROLE_STUDENT");

        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            userRepository,
            mock(RoleRepository.class),
            mock(RefreshTokenRepository.class),
            mock(PasswordEncoder.class),
            "",
            "",
            "user@example.com",
            "secure-reset-password"
        );

        IllegalStateException error = assertThrows(
            IllegalStateException.class,
            () -> bootstrap.run(mock(ApplicationArguments.class))
        );
        assertEquals("The configured password-reset account is not a coordinator.", error.getMessage());
    }

    @Test
    void rejectsSimultaneousBootstrapAndResetCredentials() {
        CoordinatorAccountBootstrap bootstrap = new CoordinatorAccountBootstrap(
            mock(UserRepository.class),
            mock(RoleRepository.class),
            mock(RefreshTokenRepository.class),
            mock(PasswordEncoder.class),
            "coordinator@example.com",
            "secure-bootstrap-password",
            "coordinator@example.com",
            "secure-reset-password"
        );

        IllegalStateException error = assertThrows(
            IllegalStateException.class,
            () -> bootstrap.run(mock(ApplicationArguments.class))
        );
        assertEquals("Configure either coordinator bootstrap or coordinator reset, not both.", error.getMessage());
    }
}

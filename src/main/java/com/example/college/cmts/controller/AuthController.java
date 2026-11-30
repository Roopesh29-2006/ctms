package com.example.college.cmts.controller;

import com.example.college.cmts.dto.AuthDtos.*;
import com.example.college.cmts.entity.User;
import com.example.college.cmts.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
        @RequestBody(required = false) RefreshRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        authService.logout(request, currentUser);
    }

    @GetMapping("/me")
    public UserProfileResponse me(@AuthenticationPrincipal User currentUser) {
        return authService.toProfile(currentUser);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('COORDINATOR', 'DEPT_HEAD')")
    public UserProfileResponse createUser(@RequestBody RegisterUserRequest request) {
        return authService.registerUser(request);
    }
}
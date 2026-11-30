package com.example.college.cmts.dto;

public class AuthDtos {

    public record LoginRequest(
        String email,
        String password
    ) {}

    public record RefreshRequest(
        String refreshToken
    ) {}

    public record RegisterUserRequest(
        String email,
        String password,
        String roleCode,
        Long driverId
    ) {}

    public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        UserProfileResponse user
    ) {}

    public record UserProfileResponse(
        Long id,
        String email,
        String roleCode,
        String roleName,
        Long driverId
    ) {}
}
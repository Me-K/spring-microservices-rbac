package com.ms_user.ms_user;

public record LoginResponse(
        String accessToken,
        String tokenType,
        String role,
        Integer userId,
        String email
) {}

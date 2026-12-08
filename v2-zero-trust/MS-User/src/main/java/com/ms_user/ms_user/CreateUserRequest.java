package com.ms_user.ms_user;

public record CreateUserRequest(
        String firstName,
        String lastName,
        String email,
        String password,
        String role
) {}

package com.vieir4ndo.vieir4ndostore.user.dto;

public record UserResponse(
        Long id,
        String username,
        String email,
        String fullName,
        java.util.Set<String> roles
) {
}


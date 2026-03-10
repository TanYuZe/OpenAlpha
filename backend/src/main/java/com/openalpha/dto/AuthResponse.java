package com.openalpha.dto;

public record AuthResponse(
        String token,
        String tokenType,
        String email,
        String subscriptionTier,
        long expiresIn
) {
    public AuthResponse(String token, String email, String subscriptionTier, long expiresIn) {
        this(token, "Bearer", email, subscriptionTier, expiresIn);
    }
}

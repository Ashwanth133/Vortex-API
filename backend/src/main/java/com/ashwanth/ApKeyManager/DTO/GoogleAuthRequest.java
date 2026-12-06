package com.ashwanth.ApKeyManager.DTO;

public record GoogleAuthRequest(
        String idToken,
        String mode,
        String name,
        Integer age,
        String password,
        String confirmPassword
) {
}

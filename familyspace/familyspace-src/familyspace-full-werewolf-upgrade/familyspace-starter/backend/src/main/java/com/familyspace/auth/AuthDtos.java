package com.familyspace.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 40) String password,
            @Size(max = 80) String nickname,
            @NotBlank @Size(min = 4, max = 8) String verificationCode
    ) {}

    public record VerificationCodeRequest(
            @NotBlank @Email String email,
            String purpose
    ) {}

    public record VerificationCodeResponse(String email, String message, Integer expireMinutes, String devCode) {}

    public record LoginRequest(
            @NotBlank String account,
            @NotBlank String password,
            String loginType
    ) {}

    public record AuthResponse(Long userId, String publicId, String email, String role, Integer status, String token) {}
}

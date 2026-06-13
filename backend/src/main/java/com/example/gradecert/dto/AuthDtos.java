package com.example.gradecert.dto;

import com.example.gradecert.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(Long id, String token, String username, String displayName, String userNo, Role role) {
    }

    public record RegisterRequest(
            @NotBlank String username,
            @NotBlank @Size(min = 6, max = 128) String password,
            @NotBlank String displayName,
            @NotBlank String userNo,
            @NotNull Role role
    ) {
    }

    public record RegisterResponse(AccountView account, boolean canLogin, String message) {
    }

    public record AccountView(
            Long id,
            String username,
            String displayName,
            String userNo,
            Role role,
            boolean enabled,
            Instant createdAt
    ) {
    }
}

package com.example.gradecert.auth;

import com.example.gradecert.domain.Role;

public record UserSession(Long userId, String username, String displayName, String userNo, Role role) {
}


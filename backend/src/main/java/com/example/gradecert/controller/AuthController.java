package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.dto.AuthDtos.LoginRequest;
import com.example.gradecert.dto.AuthDtos.LoginResponse;
import com.example.gradecert.dto.AuthDtos.RegisterRequest;
import com.example.gradecert.dto.AuthDtos.RegisterResponse;
import com.example.gradecert.service.AuditService;
import com.example.gradecert.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final AuditService auditService;

    public AuthController(AuthService authService, AuditService auditService) {
        this.authService = authService;
        this.auditService = auditService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request.username(), request.password());
        auditService.log("LOGIN", "USER", request.username(), "OK", "账号登录");
        return ApiResponse.ok(response);
    }

    @PostMapping("/register")
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);
        auditService.log(
                "REGISTER",
                "USER",
                response.account().username(),
                response.canLogin() ? "ACTIVE" : "PENDING_AUTH",
                response.message()
        );
        return ApiResponse.ok(response);
    }
}

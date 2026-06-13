package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.dto.VerifyDtos.VerifyRequest;
import com.example.gradecert.dto.VerifyDtos.VerifyResponse;
import com.example.gradecert.service.VerificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class VerificationController {
    private final VerificationService verificationService;

    public VerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping("/verify")
    public ApiResponse<VerifyResponse> verify(@RequestBody VerifyRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.ok(verificationService.verify(request, servletRequest));
    }
}


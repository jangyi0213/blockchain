package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.dto.CredentialDtos.CorrectCredentialRequest;
import com.example.gradecert.dto.CredentialDtos.CredentialView;
import com.example.gradecert.dto.CredentialDtos.IssueCredentialRequest;
import com.example.gradecert.dto.CredentialDtos.RevokeCredentialRequest;
import com.example.gradecert.service.CredentialService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/credentials")
public class CredentialController {
    private final CredentialService credentialService;

    public CredentialController(CredentialService credentialService) {
        this.credentialService = credentialService;
    }

    @PostMapping("/issue")
    public ApiResponse<CredentialView> issue(@Valid @RequestBody IssueCredentialRequest request) {
        return ApiResponse.ok(credentialService.issue(request));
    }

    @GetMapping
    public ApiResponse<List<CredentialView>> list() {
        return ApiResponse.ok(credentialService.list());
    }

    @GetMapping("/{recordId}")
    public ApiResponse<CredentialView> detail(@PathVariable String recordId) {
        return ApiResponse.ok(credentialService.detail(recordId));
    }

    @PostMapping("/{recordId}/revoke")
    public ApiResponse<CredentialView> revoke(
            @PathVariable String recordId,
            @Valid @RequestBody RevokeCredentialRequest request
    ) {
        return ApiResponse.ok(credentialService.revoke(recordId, request));
    }

    @PostMapping("/{recordId}/correct")
    public ApiResponse<CredentialView> correct(
            @PathVariable String recordId,
            @Valid @RequestBody CorrectCredentialRequest request
    ) {
        return ApiResponse.ok(credentialService.correct(recordId, request));
    }
}


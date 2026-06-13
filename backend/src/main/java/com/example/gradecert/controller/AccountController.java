package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.dto.AuthDtos.AccountView;
import com.example.gradecert.service.AuditService;
import com.example.gradecert.service.AuthService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AuthService authService;
    private final AuditService auditService;

    public AccountController(AuthService authService, AuditService auditService) {
        this.authService = authService;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<AccountView>> list() {
        return ApiResponse.ok(authService.listAccounts());
    }

    @PostMapping("/{id}/authorize")
    public ApiResponse<AccountView> authorize(@PathVariable Long id) {
        AccountView account = authService.authorizeAccount(id);
        auditService.log("ACCOUNT_AUTHORIZE", "USER", account.username(), "ENABLED", "管理员授权账号");
        return ApiResponse.ok(account);
    }

    @PostMapping("/{id}/disable")
    public ApiResponse<AccountView> disable(@PathVariable Long id) {
        AccountView account = authService.disableAccount(id);
        auditService.log("ACCOUNT_DISABLE", "USER", account.username(), "DISABLED", "管理员禁用账号");
        return ApiResponse.ok(account);
    }
}

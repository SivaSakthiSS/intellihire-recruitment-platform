package com.intellihire.user.controller;

import com.intellihire.common.ApiResponse;
import com.intellihire.security.UserPrincipal;
import com.intellihire.user.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/export")
    public ResponseEntity<ApiResponse<Map<String, Object>>> exportMyData(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(accountService.exportMyData(principal.getId())));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> deleteMyAccount(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        accountService.deleteMyAccount(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Account deleted and sessions revoked"));
    }
}

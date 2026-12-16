
package com.procureflow.controller;

import com.procureflow.auth.AuthService;
import com.procureflow.web.dto.LoginRequest;
import com.procureflow.web.dto.LoginResponse;
import com.procureflow.common.config.RefreshProperties;
import com.procureflow.web.dto.MeResponse;
import com.procureflow.web.dto.RefreshResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshProperties refreshProperties;
    private final boolean cookieSecure;

    public AuthController(
            AuthService authService,
            RefreshProperties refreshProperties,
            @Value("${procureflow.cookie.secure:true}")
            boolean cookieSecure
    ) {
        this.authService = authService;
        this.refreshProperties = refreshProperties;
        this.cookieSecure = cookieSecure;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(
                    value = "X-Forwarded-For",
                    required = false
            ) String forwardedFor,
            jakarta.servlet.http.HttpServletRequest httpRequest
    ) {

        String clientIp = forwardedFor != null
                ? forwardedFor.split(",")[0].trim()
                : httpRequest.getRemoteAddr();

        AuthService.LoginResult result = authService.login(
                request.email(),
                request.password(),
                clientIp
        );

        ResponseCookie refreshCookie = ResponseCookie
                .from("pf_refresh", result.refreshToken())
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(
                        refreshProperties.ttlDays()
                ))
                .build();

        LoginResponse response = new LoginResponse(
                result.accessToken(),
                result.expiresInSeconds(),
                result.userId(),
                result.email(),
                result.fullName(),
                result.role(),
                result.departmentId()
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        refreshCookie.toString()
                )
                .body(response);
    }
    @GetMapping("/me")
    public ResponseEntity<MeResponse> getCurrentUser(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long userId = Long.valueOf(jwt.getSubject());

        MeResponse response = authService.getCurrentUser(userId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> refresh(
            @CookieValue(
                    name = "pf_refresh",
                    required = false
            ) String rawRefreshToken
    ) {

        AuthService.RefreshResult result =
                authService.refresh(rawRefreshToken);

        ResponseCookie refreshCookie = ResponseCookie
                .from("pf_refresh", result.refreshToken())
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(
                        refreshProperties.ttlDays()
                ))
                .build();

        RefreshResponse response = new RefreshResponse(
                result.accessToken(),
                result.expiresInSeconds()
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        refreshCookie.toString()
                )
                .body(response);
    }
}

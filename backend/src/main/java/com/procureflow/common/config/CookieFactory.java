
package com.procureflow.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class CookieFactory {

    private static final String COOKIE_NAME = "pf_refresh";

    private static final String COOKIE_PATH = "/api/v1/auth";

    private final RefreshProperties refreshProperties;
    private final boolean secure;

    public CookieFactory(
            RefreshProperties refreshProperties,
            @Value("${procureflow.cookie.secure:true}") boolean secure
    ) {
        this.refreshProperties = refreshProperties;
        this.secure = secure;
    }

    public ResponseCookie createRefreshCookie(String token) {

        return ResponseCookie.from(COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ofDays(refreshProperties.ttlDays()))
                .build();
    }

    public ResponseCookie clearRefreshCookie() {

        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
    }
}


package com.procureflow.auth;
import com.procureflow.common.config.JwtProperties;
import com.procureflow.org.domain.User;
import com.procureflow.org.repository.UserRepository;
import com.procureflow.web.dto.MeResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final LoginRateLimiter loginRateLimiter;
    private final JwtProperties jwtProperties;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            LoginRateLimiter loginRateLimiter,
            JwtProperties jwtProperties
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.loginRateLimiter = loginRateLimiter;
        this.jwtProperties = jwtProperties;
    }

    public LoginResult login(
            String email,
            String password,
            String clientIp
    ) {

        // 1. Check the IP rate limit first.
        if (!loginRateLimiter.isAllowed(clientIp)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many login attempts. Try again later."
            );
        }

        // 2. Find the user.
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid email or password"
                        )
                );

        // 3. Reject disabled accounts.
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        // 4. Verify the password.
        if (!passwordEncoder.matches(
                password,
                user.getPasswordHash()
        )) {
            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        // 5. Obtain the user's role and department.
        String role = user.getRole().name();

        Long departmentId = user.getDepartment() != null
                ? user.getDepartment().getId()
                : null;

        // 6. Generate the access token.
        String accessToken = jwtService.generateAccessToken(
                user.getId(),
                role,
                departmentId
        );

        // 7. Create the refresh token.
        String refreshToken =
                refreshTokenService.createRefreshToken(user);

        return new LoginResult(
                accessToken,
                jwtProperties.accessTtlMinutes() * 60,
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                role,
                departmentId,
                refreshToken
        );
    }

    public record LoginResult(
            String accessToken,
            long expiresInSeconds,
            Long userId,
            String email,
            String fullName,
            String role,
            Long departmentId,
            String refreshToken
    ) {}


    public record RefreshResult(
            String accessToken,
            long expiresInSeconds,
            String refreshToken
    ) {}
    @Transactional(readOnly = true)
    public MeResponse getCurrentUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        Long departmentId = user.getDepartment() != null
                ? user.getDepartment().getId()
                : null;

        return new MeResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole().name(),
                departmentId
        );
    }

    public RefreshResult refresh(String rawRefreshToken) {

        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BadCredentialsException(
                    "Refresh token is missing"
            );
        }

        RefreshTokenService.RotatedRefreshToken rotated =
                refreshTokenService.rotateRefreshToken(rawRefreshToken);

        User user = userRepository.findById(rotated.userId())
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid refresh token"
                        )
                );

        if (!Boolean.TRUE.equals(user.getEnabled())) {

            refreshTokenService.revokeRefreshToken(
                    rotated.rawToken()
            );

            throw new BadCredentialsException(
                    "User account is disabled"
            );
        }

        String role = user.getRole().name();

        Long departmentId = user.getDepartment() != null
                ? user.getDepartment().getId()
                : null;

        String accessToken = jwtService.generateAccessToken(
                user.getId(),
                role,
                departmentId
        );

        return new RefreshResult(
                accessToken,
                jwtProperties.accessTtlMinutes() * 60,
                rotated.rawToken()
        );
    }
}

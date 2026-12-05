package com.chocolatada.webmmorpg.auth.api;

import com.chocolatada.webmmorpg.auth.security.InMemoryRateLimiter;
import com.chocolatada.webmmorpg.auth.security.JwtTokenService;
import com.chocolatada.webmmorpg.auth.security.TrustedProxyResolver;
import com.chocolatada.webmmorpg.auth.service.AuthException;
import com.chocolatada.webmmorpg.auth.service.AuthService;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final InMemoryRateLimiter limiter;
    private final TrustedProxyResolver clientIp;
    private final String sameSite;
    private final boolean configuredSecure;
    private final String cookieDomain;
    private final String cookiePath;
    private final Duration tokenTtl;

    public AuthController(AuthService authService, InMemoryRateLimiter limiter,
                          TrustedProxyResolver clientIp, JwtTokenService tokenService,
                          @Value("${auth.cookie.same-site:Lax}") String sameSite,
                          @Value("${auth.cookie.secure:false}") boolean configuredSecure,
                          @Value("${auth.cookie.domain:}") String cookieDomain,
                          @Value("${auth.cookie.path:/}") String cookiePath) {
        this.authService = authService;
        this.limiter = limiter;
        this.clientIp = clientIp;
        this.sameSite = sameSite;
        this.configuredSecure = configuredSecure;
        this.cookieDomain = cookieDomain;
        this.cookiePath = cookiePath;
        this.tokenTtl = tokenService.getTtl();
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody CredentialsRequest request,
                                                      HttpServletRequest servletRequest) {
        limiter.recordRegistration(clientIp.resolveClientIp(servletRequest));
        authService.register(request.email(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<Void>success(null, "Usuario registrado exitosamente"));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginPayload>> login(@Valid @RequestBody CredentialsRequest request,
                                                            HttpServletRequest servletRequest,
                                                            HttpServletResponse servletResponse) {
        String ip = clientIp.resolveClientIp(servletRequest);
        limiter.ensureLoginAllowed(ip);
        try {
            AuthService.LoginResult result = authService.login(request.email(), request.password());
            limiter.clearLoginFailures(ip);
            boolean secure = configuredSecure || servletRequest.isSecure() || "None".equalsIgnoreCase(sameSite);
            ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie.from("auth_jwt", result.jwt())
                    .httpOnly(true)
                    .secure(secure)
                    .sameSite(sameSite)
                    .path(cookiePath)
                    .maxAge(tokenTtl);
            if (cookieDomain != null && !cookieDomain.isBlank()) cookie.domain(cookieDomain);
            servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.build().toString());
            return ResponseEntity.ok(ApiResponse.success(new LoginPayload(result.jwt()), result.message()));
        } catch (AuthException exception) {
            if (exception.getStatus() == HttpStatus.UNAUTHORIZED) limiter.recordLoginFailure(ip);
            throw exception;
        }
    }

    public record CredentialsRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 512) String password) {}
    public record LoginPayload(String jwt) {}
}


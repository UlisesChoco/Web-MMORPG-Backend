package com.chocolatada.webmmorpg.auth.security;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenService tokenService;

    public JwtAuthenticationFilter(JwtTokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getServletPath();
        if (("/auth/login".equals(path) || "/auth/register".equals(path))
                && "POST".equalsIgnoreCase(request.getMethod())) return true;
        if (!"GET".equalsIgnoreCase(request.getMethod())) return false;
        if (path.equals("/combat-history/recent")
                || path.equals("/fatal-combat-replay/recent-fatalities")
                || (path.startsWith("/fatal-combat-replay/")
                    && path.substring("/fatal-combat-replay/".length()).indexOf('/') < 0)) return true;
        return path.equals("/map") || path.startsWith("/map/") || path.equals("/enemy")
                || path.startsWith("/enemy/") || path.equals("/npc") || path.startsWith("/npc/")
                || path.equals("/npc-item") || path.startsWith("/npc-item/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = readCookie(request, "auth_jwt");
        if (token == null) {
            unauthorized(response);
            return;
        }
        try {
            DecodedJWT jwt = tokenService.verifyAccessToken(token);
            request.setAttribute("authenticatedUserId", jwt.getClaim("userId").asLong());
            request.setAttribute("authenticatedUserEmail", jwt.getClaim("email").asString());
            filterChain.doFilter(request, response);
        } catch (JWTVerificationException | IllegalArgumentException exception) {
            unauthorized(response);
        }
    }

    private String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) if (name.equals(cookie.getName())) return cookie.getValue();
        return null;
    }

    private void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"data\":null,\"message\":{\"type\":\"error\",\"text\":\"No autorizado\"}}");
    }
}

package com.chocolatada.webmmorpg.auth.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenService {
    private final Algorithm algorithm;
    private final Duration ttl;

    public JwtTokenService(@Value("${auth.jwt.secret}") String secret,
                           @Value("${auth.jwt.ttl:PT24H}") Duration ttl) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.ttl = ttl;
    }

    public String issue(Long userId, String email) {
        Instant now = Instant.now();
        return JWT.create()
                .withClaim("userId", userId)
                .withClaim("email", email)
                .withClaim("type", "login")
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(now.plus(ttl)))
                .sign(algorithm);
    }

    public DecodedJWT verifyAccessToken(String token) throws JWTVerificationException {
        DecodedJWT jwt = JWT.require(algorithm).build().verify(token);
        Long userId = jwt.getClaim("userId").asLong();
        String email = jwt.getClaim("email").asString();
        if (!"login".equals(jwt.getClaim("type").asString()) || userId == null || email == null || email.isBlank()) {
            throw new JWTVerificationException("Invalid access token claims");
        }
        return jwt;
    }

    public Duration getTtl() { return ttl; }
}

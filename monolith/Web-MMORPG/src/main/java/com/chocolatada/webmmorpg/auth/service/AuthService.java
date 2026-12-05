package com.chocolatada.webmmorpg.auth.service;

import com.chocolatada.webmmorpg.auth.entity.UserEntity;
import com.chocolatada.webmmorpg.auth.entity.UserStatus;
import com.chocolatada.webmmorpg.auth.repository.UserRepository;
import com.chocolatada.webmmorpg.auth.security.JwtTokenService;
import com.chocolatada.webmmorpg.auth.security.PasswordService;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordService passwords;
    private final JwtTokenService tokens;

    public AuthService(UserRepository users, PasswordService passwords, JwtTokenService tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public void register(String email, String password) {
        validateEmail(email);
        try {
            passwords.validateNewPassword(password);
        } catch (IllegalArgumentException exception) {
            throw new AuthException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
        if (users.existsByEmail(email)) {
            throw new AuthException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email");
        }
        try {
            users.saveAndFlush(new UserEntity(email, passwords.encode(password), UserStatus.ACTIVE));
        } catch (DataIntegrityViolationException exception) {
            // The unique database index remains authoritative under concurrent registrations.
            throw new AuthException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email");
        }
    }

    @Transactional
    public LoginResult login(String email, String password) {
        validateEmail(email);
        UserEntity user = users.findByEmail(email).orElse(null);
        if (user == null || user.getStatus() != UserStatus.ACTIVE || !passwords.matches(password, user.getPassword())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Las credenciales proporcionadas son inválidas");
        }
        return new LoginResult("Login exitoso", tokens.issue(user.getId(), user.getEmail()));
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank() || email.length() > 255
                || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "El email tiene un formato inválido");
        }
    }

    public record LoginResult(String message, String jwt) {}
}


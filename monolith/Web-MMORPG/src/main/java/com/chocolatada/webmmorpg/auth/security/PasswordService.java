package com.chocolatada.webmmorpg.auth.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordService {
    private static final String FORMAT_PREFIX = "{bcrypt-sha256-v1}";
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
    private final CommonPasswordBlocklist blocklist;

    public PasswordService(CommonPasswordBlocklist blocklist) {
        this.blocklist = blocklist;
    }

    public void validateNewPassword(String password) {
        if (password == null) throw new IllegalArgumentException("La contraseña es obligatoria");
        int length = password.codePointCount(0, password.length());
        if (length < 12 || length > 128) {
            throw new IllegalArgumentException("La contraseña debe tener entre 12 y 128 caracteres");
        }
        if (blocklist.contains(password)) {
            throw new IllegalArgumentException("La contraseña es demasiado común");
        }
    }

    public String encode(String rawPassword) {
        return FORMAT_PREFIX + bcrypt.encode(prehash(rawPassword));
    }

    public boolean matches(String rawPassword, String storedPassword) {
        if (storedPassword == null || rawPassword == null) return false;
        if (storedPassword.startsWith(FORMAT_PREFIX)) {
            return bcrypt.matches(prehash(rawPassword), storedPassword.substring(FORMAT_PREFIX.length()));
        }
        // Existing rows store the original BCrypt representation; keep validating them as-is.
        return bcrypt.matches(rawPassword, storedPassword);
    }

    private String prehash(String password) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is not available", impossible);
        }
    }
}

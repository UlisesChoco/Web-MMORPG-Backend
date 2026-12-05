package com.chocolatada.webmmorpg.auth.security;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class CommonPasswordBlocklist {
    private final Set<String> entries;

    public CommonPasswordBlocklist() {
        try (InputStream stream = new ClassPathResource("auth/common-passwords-v1.txt").getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            entries = reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .map(line -> line.toLowerCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load local common password blocklist", exception);
        }
    }

    public boolean contains(String password) {
        return entries.contains(password.toLowerCase(Locale.ROOT));
    }
}

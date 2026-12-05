package com.chocolatada.webmmorpg.auth.security;

import com.chocolatada.webmmorpg.auth.service.AuthException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class InMemoryRateLimiter {
    private static final int MAX_TRACKED_IPS_PER_LIMITER = 10_000;
    private static final int LOGIN_LIMIT = 5;
    private static final int REGISTRATION_LIMIT = 5;
    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
    private static final Duration REGISTRATION_WINDOW = Duration.ofHours(1);

    private final ConcurrentHashMap<String, Window> loginFailures = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Window> registrations = new ConcurrentHashMap<>();
    private final Object loginLock = new Object();
    private final Object registrationLock = new Object();

    public void ensureLoginAllowed(String ip) {
        synchronized (loginLock) {
            Window state = loginFailures.get(ip);
            if (state == null) {
                ensureCapacityForNewIp(loginFailures, LOGIN_WINDOW, ip);
                return;
            }
            evictOld(state, LOGIN_WINDOW, Instant.now());
            if (state.events.isEmpty()) {
                loginFailures.remove(ip, state);
                ensureCapacityForNewIp(loginFailures, LOGIN_WINDOW, ip);
                return;
            }
            if (state.events.size() >= LOGIN_LIMIT) throw tooManyRequests();
        }
    }

    public void recordLoginFailure(String ip) {
        synchronized (loginLock) {
            record(loginFailures, ip, LOGIN_WINDOW, LOGIN_LIMIT);
        }
    }

    public void clearLoginFailures(String ip) {
        synchronized (loginLock) {
            loginFailures.remove(ip);
        }
    }

    public void recordRegistration(String ip) {
        synchronized (registrationLock) {
            record(registrations, ip, REGISTRATION_WINDOW, REGISTRATION_LIMIT);
        }
    }

    private void record(ConcurrentHashMap<String, Window> map, String ip, Duration window, int limit) {
        Instant now = Instant.now();
        Window state = map.get(ip);
        if (state == null) {
            ensureCapacityForNewIp(map, window, ip);
            state = map.computeIfAbsent(ip, ignored -> new Window());
        }
        evictOld(state, window, now);
        if (state.events.size() >= limit) throw tooManyRequests();
        state.events.addLast(now);
    }

    private void ensureCapacityForNewIp(ConcurrentHashMap<String, Window> map, Duration window, String ip) {
        if (map.containsKey(ip)) return;
        if (map.size() >= MAX_TRACKED_IPS_PER_LIMITER) pruneExpired(map, window, Instant.now());
        if (!map.containsKey(ip) && map.size() >= MAX_TRACKED_IPS_PER_LIMITER) throw tooManyRequests();
    }

    private void evictOld(Window state, Duration window, Instant now) {
        Instant cutoff = now.minus(window);
        while (!state.events.isEmpty() && !state.events.peekFirst().isAfter(cutoff)) state.events.removeFirst();
    }

    private void pruneExpired(ConcurrentHashMap<String, Window> map, Duration window, Instant now) {
        for (Map.Entry<String, Window> entry : map.entrySet()) {
            Window state = entry.getValue();
            evictOld(state, window, now);
            if (state.events.isEmpty()) map.remove(entry.getKey(), state);
        }
    }

    private AuthException tooManyRequests() {
        return new AuthException(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas solicitudes. Intenta nuevamente más tarde.");
    }

    private static final class Window {
        private final Deque<Instant> events = new ArrayDeque<>();
    }
}

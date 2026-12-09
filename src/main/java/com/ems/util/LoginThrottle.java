package com.ems.util;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Locks one email + client IP key temporarily after repeated failed logins. */
public final class LoginThrottle {
    private record Attempts(int count, Instant lastAttempt) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final int limit;
    private final Duration lockFor;

    public LoginThrottle(int limit, Duration lockFor) {
        this.limit = limit;
        this.lockFor = lockFor;
    }

    public boolean isLocked(String key) {
        Attempts a = attempts.get(key);
        if (a == null) {
            return false;
        }
        if (Instant.now().isAfter(a.lastAttempt().plus(lockFor))) {
            attempts.remove(key);
            return false;
        }
        return a.count() >= limit;
    }

    public void failed(String key) {
        attempts.merge(key, new Attempts(1, Instant.now()),
                (old, one) -> new Attempts(old.count() + 1, Instant.now()));
    }

    public void succeeded(String key) {
        attempts.remove(key);
    }
}

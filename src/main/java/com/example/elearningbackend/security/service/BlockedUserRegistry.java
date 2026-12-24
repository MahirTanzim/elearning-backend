package com.example.elearningbackend.security.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.example.elearningbackend.modules.users.application.service.UserAccountService;

/**
 * Remembers which users are blocked, for as long as their old access tokens could still be valid.
 * In memory, so it works for ONE backend instance. With several instances it must move to a shared store.
 */
@Component
public class BlockedUserRegistry {

    private final Map<Long, Instant> blockedUntil = new ConcurrentHashMap<>();
    private final long holdSeconds;
    private final UserAccountService userAccounts;

    public BlockedUserRegistry(@Value("${app.jwt.access-token-minutes}") long accessTokenMinutes,
                               UserAccountService userAccounts) {
        this.holdSeconds = (accessTokenMinutes + 1) * 60;   // one spare minute
        this.userAccounts = userAccounts;
    }

    public void block(Long userId) {
        blockedUntil.put(userId, Instant.now().plusSeconds(holdSeconds));
    }

    public void unblock(Long userId) {
        blockedUntil.remove(userId);
    }

    public boolean isBlocked(Long userId) {
        Instant until = blockedUntil.get(userId);
        if (until == null) return false;
        if (until.isBefore(Instant.now())) {
            blockedUntil.remove(userId, until);
            return false;
        }
        return true;
    }

    /** After a restart, the list would be empty: rebuild it from the database. */
    @EventListener(ApplicationReadyEvent.class)
    public void loadAtStartup() {
        userAccounts.findInactiveIds().forEach(this::block);
    }
}
package com.kohs.duels.duel;

import java.util.UUID;

public class DuelRequest {

    private final UUID sender;
    private final UUID target;
    private final long createdAt;
    private final long expiresAt;

    public DuelRequest(UUID sender, UUID target, int expireSeconds) {
        this.sender = sender;
        this.target = target;
        this.createdAt = System.currentTimeMillis();
        this.expiresAt = createdAt + (expireSeconds * 1000L);
    }

    public UUID getSender() {
        return sender;
    }

    public UUID getTarget() {
        return target;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }

    public int getRemainingSeconds() {
        long remaining = expiresAt - System.currentTimeMillis();
        return (int) Math.max(0, remaining / 1000);
    }
}

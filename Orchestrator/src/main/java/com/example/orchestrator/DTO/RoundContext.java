package com.example.orchestrator.DTO;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Mutable POJO. Scheduler is single writer.
 */
@RequiredArgsConstructor
@Getter
@Setter
public class RoundContext {
    private final String roundId;
    private long pollIntervalMs;
    private boolean shouldPoll;
    private Instant backoffUntil;
    private long priority;
    //TODO: fix priority part cause its very random
//    Instant streamingSince;
//    Instant demotionEligibleAt;


    public RoundContext(String roundId, long pollIntervalMs, boolean shouldPoll, Instant backoffUntil, long priority) {
        this.roundId = roundId;
        this.pollIntervalMs = pollIntervalMs;
        this.shouldPoll = shouldPoll;
        this.backoffUntil = backoffUntil;
        this.priority = priority;
    }

    public String getRoundId() {
        return roundId;
    }

    public long getPollIntervalMs() {
        return pollIntervalMs;
    }

    public void setPollIntervalMs(long pollIntervalMs) {
        this.pollIntervalMs = pollIntervalMs;
    }

    public boolean isShouldPoll() {
        return shouldPoll;
    }

    public void setShouldPoll(boolean shouldPoll) {
        this.shouldPoll = shouldPoll;
    }

    public Instant getBackoffUntil() {
        return backoffUntil;
    }

    public void setBackoffUntil(Instant backoffUntil) {
        this.backoffUntil = backoffUntil;
    }

    public long getPriority() {
        return priority;
    }

    public void setPriority(long priority) {
        this.priority = priority;
    }
}

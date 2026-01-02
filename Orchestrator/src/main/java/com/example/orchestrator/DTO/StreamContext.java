package com.example.orchestrator.DTO;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Small cooperative cancellation context for a streaming task.
 */
public class StreamContext {
    private final AtomicBoolean stopRequested = new AtomicBoolean(false);

    public void requestStop() {
        stopRequested.set(true);
    }

    public boolean isStopRequested() {
        return stopRequested.get();
    }
}
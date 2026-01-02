package com.example.orchestrator.DTO;

import java.util.concurrent.Future;

/**
 * Handle for a running stream: the future and the context used for cooperative shutdown.
 */
public class StreamHandle {
    private final Future<?> future;
    private final StreamContext context;

    public StreamHandle(Future<?> future, StreamContext context) {
        this.future = future;
        this.context = context;
    }

    public Future<?> future() {
        return future;
    }

    public StreamContext context() {
        return context;
    }
}

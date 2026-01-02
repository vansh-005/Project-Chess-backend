package com.example.engineservice.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.io.File;

@Component
public class StockfishHealthIndicator implements HealthIndicator {

    private final String enginePath;

    public StockfishHealthIndicator(
            @org.springframework.beans.factory.annotation.Value("${engine.binary.path}")
            String enginePath
    ) {
        this.enginePath = enginePath;
    }

    @Override
    public Health health() {
        File binary = new File(enginePath);

        if (!binary.exists()) {
            return Health.down()
                    .withDetail("error", "Stockfish binary not found")
                    .withDetail("path", enginePath)
                    .build();
        }

        if (!binary.canExecute()) {
            return Health.down()
                    .withDetail("error", "Stockfish binary not executable")
                    .withDetail("path", enginePath)
                    .build();
        }

        return Health.up()
                .withDetail("engine", "stockfish")
                .withDetail("path", enginePath)
                .build();
    }
}

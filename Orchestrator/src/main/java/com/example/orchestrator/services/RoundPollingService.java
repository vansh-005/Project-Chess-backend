package com.example.orchestrator.services;

import com.example.orchestrator.DTO.PollingInstruction;
import com.example.orchestrator.events.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RoundPollingService {

    private final Logger log = LoggerFactory.getLogger(RoundPollingService.class);

    @Qualifier("roundPollingExecutor")
    private final ScheduledExecutorService schedulerExecutor;

    private final PgnGameIdService pgnGameIdService;
    private final RestTemplate lichessRestTemplate;
    private final ApplicationEventPublisher publisher; // publish rate-limit/failure events

    @Value("${lichess.base-url}")
    private String lichessBaseUrl;


    private final Map<String, ScheduledFuture<?>> runningTasks = new ConcurrentHashMap<>();
    private final AtomicInteger inFlightPolls = new AtomicInteger(0);

    // --- listen for scheduler instructions ------------------------------------------------
    @EventListener
    public void onPollingInstructions(PollingInstructionsEvent event) {
        List<PollingInstruction> instructions = event.instructions();
        reconcile(instructions);
    }

    public void reconcile(List<PollingInstruction> instructions) {
        final var instructedIds = instructions.stream().map(PollingInstruction::roundId).collect(java.util.stream.Collectors.toSet());

        for (PollingInstruction instr : instructions) {
            if (!instr.enabled()) {
                cancelIfRunning(instr.roundId());
                continue;
            }

            ScheduledFuture<?> existing = runningTasks.get(instr.roundId());
            if (existing == null || existing.isCancelled()) {
                schedule(instr);
            } else {
                cancelIfRunning(instr.roundId());
                schedule(instr);
            }
        }

        // cancel tasks not in instructions
        runningTasks.keySet().stream()
                .filter(rid -> !instructedIds.contains(rid))
                .forEach(this::cancelIfRunning);
    }

    private void schedule(PollingInstruction instr) {
        Runnable task = () -> {
            inFlightPolls.incrementAndGet();
            try {
                pollRound(instr.roundId());
            } finally {
                inFlightPolls.decrementAndGet();
            }
        };

        ScheduledFuture<?> future = schedulerExecutor.scheduleAtFixedRate(
                task,
                jitter(),
                Math.max(100, instr.pollIntervalMs()),
                TimeUnit.MILLISECONDS
        );

        runningTasks.put(instr.roundId(), future);
        log.info("Scheduled poll for round={} intervalMs={}", instr.roundId(), instr.pollIntervalMs());
    }

    private void cancelIfRunning(String roundId) {
        ScheduledFuture<?> future = runningTasks.remove(roundId);
        if (future != null) {
            future.cancel(false);
            log.debug("Cancelled poll for round={}", roundId);
        }
    }

    private long jitter() {
        return ThreadLocalRandom.current().nextLong(0, 5_000);
    }

    public void pollRound(String roundId) {
        String url = lichessBaseUrl + "/broadcast/round/" + roundId + ".pgn";

        try {
            String pgn = lichessRestTemplate.getForObject(url, String.class);
            if (pgn == null || pgn.isBlank()) return;

            String[] games = pgn.split("\n\n\\[Event ");
            for (String game : games) {
                if (game == null || game.isBlank()) continue;
                String fullPgn = game.startsWith("[Event") ? game : "[Event " + game;
                String gameId = pgnGameIdService.extractGameId(fullPgn);
                sendForClassification(roundId, gameId, fullPgn);
            }

        } catch (HttpClientErrorException.TooManyRequests e) {
            log.info("Rate limited while polling round={}", roundId);
            publisher.publishEvent(new PollerRateLimitEvent(roundId, parseRetryAfter(e)));
        } catch (Exception e) {
            log.info("Poll failed for round={}", roundId, e);
            publisher.publishEvent(new PollerFailureEvent(roundId, e.getMessage()));
        }
    }

    private Instant parseRetryAfter(HttpClientErrorException.TooManyRequests e) {
        String retryAfter = e.getResponseHeaders() != null ? e.getResponseHeaders().getFirst("Retry-After") : null;
        if (retryAfter != null) {
            try { return Instant.now().plusSeconds(Long.parseLong(retryAfter)); } catch (NumberFormatException ignored) {}
        }
        return Instant.now().plusSeconds(60);
    }

    private void sendForClassification(String roundId, String gameId, String rawPgn) {
        // TODO: publish to classification service (HTTP / MQ)
        log.debug("Dispatch classification: round={} gameId={} pgnSize={}", roundId, gameId, rawPgn.length());
//        System.out.println(rawPgn);
        publisher.publishEvent(new PgnEvent(roundId, gameId, rawPgn));
    }
}

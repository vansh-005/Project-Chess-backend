package com.example.orchestrator.services;

import com.example.orchestrator.DTO.StreamContext;
import com.example.orchestrator.DTO.StreamHandle;
import com.example.orchestrator.events.ClassificationEvent;
import com.example.orchestrator.events.PollerFailureEvent;
import com.example.orchestrator.events.PollerRateLimitEvent;
import com.example.orchestrator.events.StreamingInstructionsEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Responsible for establishing Lichess streaming connections for rounds.
 *
 * - Uses a dedicated ExecutorService injected as "roundStreamingExecutor".
 * - Accepts StreamingInstructionsEvent with list of roundIds to stream (top-N from scheduler).
 * - Maintains runningStreams map and reconciles to start/stop streams.
 * - Publishes ClassificationEvent(roundId, gameId, pgn) for downstream classification.
 */


@Service
//@RequiredArgsConstructor
public class RoundStreamingService {

    private final Logger log = LoggerFactory.getLogger(RoundStreamingService.class);

    @Value("${lichess.streaming.pool-size}")
    private int STREAMING_LIMIT;

//    @Qualifier("roundStreamingExecutor")
    private final ExecutorService streamingExecutor; // fixed thread pool, e.g. 4 threads
    private final ApplicationEventPublisher publisher;


    public RoundStreamingService(
            @Qualifier("roundStreamingExecutor") ExecutorService streamingExecutor,
            ApplicationEventPublisher publisher
    ) {
        this.streamingExecutor = streamingExecutor;
        this.publisher = publisher;
    }

    @Value("${lichess.base-url}")
    private String lichessBaseUrl;
    // running streams bookkeeping
    private final ConcurrentMap<String, StreamHandle> runningStreams = new ConcurrentHashMap<>();

    // regex to extract game id from PGN [GameURL .../roundId/gameId]
    private static final Pattern GAME_ID_PATTERN = Pattern.compile("\\[Site \".*/([^/\\]]+)\"\\]");

    // --- public API: scheduled by scheduler via event -------------------------------------

    @EventListener
    public void onStreamingInstructions(StreamingInstructionsEvent event) {
        List<String> desired = event.roundIds() == null ? List.of() : event.roundIds();
        reconcile(desired);
    }

    /**
     * Reconcile desired top-N streaming rounds with currently running streams.
     */
    public void reconcile(List<String> desiredRoundIds) {
        // defensive
        Set<String> desired = desiredRoundIds == null ? Collections.emptySet() : new HashSet<>(desiredRoundIds);

        Set<String> current = new HashSet<>(runningStreams.keySet());

        // compute diffs
        Set<String> toStart = new HashSet<>(desired);
        toStart.removeAll(current);
        String toSrt = "";
        for(String id: toStart){
            toSrt += id;
            toSrt += " ";
        }
        log.info(toSrt);
        Set<String> toStop = new HashSet<>(current);
        toStop.removeAll(desired);
        String toStp = "";
        for(String id: toStop){
            toStp += id;
            toStp += " ";
        }
        log.info(toStp);

        // stop streams that are no longer desired
        for (String r : toStop) {
            stopStreamGraceful(r);
        }

        // start new streams
        for (String r : toStart) {
            startStream(r);
        }


        log.debug("Streaming reconcile: desired={} current={} started={} stopped={}",
                desired.size(), current.size(), toStart.size(), toStop.size());
    }

    // --- start/stop helpers --------------------------------------------------------------

    public void startStream(String roundId) {
        if (roundId == null || roundId.isBlank()) return;

        // avoid double-start
        if (runningStreams.containsKey(roundId)) {
            log.debug("Stream already running for round={}", roundId);
            return;
        }

        if (runningStreams.size() >= STREAMING_LIMIT) {
            log.info("Streaming capacity full, delaying start for round={}", roundId);
            return;
        }
        StreamContext ctx = new StreamContext();

        Callable<Void> task = () -> {
            String url = lichessBaseUrl + "/stream/broadcast/round/" + roundId + ".pgn";
            log.info("Starting stream for round={} url={}", roundId, url);

            HttpURLConnection conn = null;
            try {
                URL u = new URL(url);
                conn = (HttpURLConnection) u.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15_000);
                // For streaming we often want no read timeout or large one; keep reasonable to allow detecting dead connections
                conn.setReadTimeout(0); // infinite read timeout (blocking read)
                conn.setRequestProperty("Accept", "text/plain");

                int rc = conn.getResponseCode();
                if (rc == 429) {
                    // rate limited on stream open
                    Instant retryAfter = parseRetryAfter(conn);
                    publisher.publishEvent(new PollerRateLimitEvent(roundId, retryAfter));
                    log.info("Streaming got 429 for round={}, retryAfter={}", roundId, retryAfter);
                    return null;
                } else if (rc >= 400) {
                    String msg = "HTTP " + rc + " opening stream";
                    publisher.publishEvent(new PollerFailureEvent(roundId, msg));
                    log.info("Failed to open stream for round={} rc={}", roundId, rc);
                    return null;
                }

                try (InputStream is = conn.getInputStream();
                     BufferedReader br = new BufferedReader(new InputStreamReader(is))) {

                    StringBuilder block = new StringBuilder();
                    String line;
                    boolean sawAny = false;

                    while (!ctx.isStopRequested() && (line = br.readLine()) != null) {
                        sawAny = true;
                        // accumulate lines into block. PGN blocks are separated by an empty line.
                        if (line.isBlank()) {
                            // blank line -> end of a block (if block has content)
                            if (block.length() > 0) {
                                String pgnBlock = block.toString().trim();
                                handlePgnBlock(roundId, pgnBlock);
                                block.setLength(0); // reset
                            }
                        } else {
                            block.append(line).append("\n");
                        }
                    }

                    // final block flush (if any)
                    if (!ctx.isStopRequested() && block.length() > 0) {
                        handlePgnBlock(roundId, block.toString().trim());
                    }

                    if (ctx.isStopRequested()) {
                        log.info("Stop requested for streaming round={}, exiting loop", roundId);
                    } else {
                        log.info("Stream ended naturally for round={}", roundId);
                    }
                }
                log.info("Active streaming connections={}", runningStreams.size());


            } catch (Exception e) {
                // try to surface useful info
                log.warn("Exception while streaming round=" + roundId, e);
                publisher.publishEvent(new PollerFailureEvent(roundId, e.getMessage() == null ? e.toString() : e.getMessage()));
            } finally {
                if (conn != null) try { conn.disconnect(); } catch (Exception ignored) {}
                // cleanup state in map if still present
                runningStreams.remove(roundId);
                log.info("Stream stopped for round={}", roundId);
            }

            return null;
        };

        Future<?> future = streamingExecutor.submit(task);
        runningStreams.put(roundId, new StreamHandle(future, ctx));

    }

    /**
     * Cooperative graceful stop: set stop-request flag and wait briefly for the stream to finish.
     * If it doesn't finish, cancel the future.
     */
    public void stopStreamGraceful(String roundId) {
        StreamHandle handle = runningStreams.get(roundId);
        if (handle == null) {
            log.debug("No running stream to stop for round={}", roundId);
            return;
        }

        log.info("Graceful stop requested for streaming round={}", roundId);
        log.info("Active streaming connections={}", runningStreams.size());

        // signal stop
        handle.context().requestStop();

        // wait a short grace period for it to exit on its own
        try {
            Future<?> f = handle.future();
            if (f != null) {
                // wait up to 3 seconds for graceful shutdown
                f.get(3, TimeUnit.SECONDS);
            }
        } catch (TimeoutException te) {
            log.warn("Graceful stop timeout for round={}, cancelling", roundId);
            // Cancel but do not interrupt IO aggressively - may pass true if you want interrupt
            handle.future().cancel(true);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted waiting for stream to stop for round={}", roundId);
            handle.future().cancel(true);
        } catch (ExecutionException ee) {
            log.debug("Stream task completed with exception for round={}: {}", roundId, ee.getMessage());
        } finally {
            runningStreams.remove(roundId);
            log.info("stopStreamGraceful finished for round={}", roundId);
        }
    }

    // --- helpers -------------------------------------------------------------------------

    private void handlePgnBlock(String roundId, String pgnBlock) {
        if (pgnBlock == null || pgnBlock.isBlank()) return;

        // We need a gameId — extract via [Site ".../<gameId>"]
        String gameId = extractGameId(pgnBlock);
        // Publish classification event for downstream processing
        publisher.publishEvent(new ClassificationEvent(roundId, gameId, pgnBlock));
        log.debug("Streaming dispatch classification: round={} gameId={} pgnSize={}", roundId, gameId, pgnBlock.length());
    }

    private String extractGameId(String pgn) {
        Matcher m = GAME_ID_PATTERN.matcher(pgn);
        return m.find() ? m.group(1) : UUID.randomUUID().toString();
    }

    private Instant parseRetryAfter(HttpURLConnection conn) {
        String ra = conn.getHeaderField("Retry-After");
        if (ra != null) {
            try {
                return Instant.now().plusSeconds(Long.parseLong(ra));
            } catch (NumberFormatException ignored) {}
        }
        // default backoff
        return Instant.now().plusSeconds(60);
    }

    // convenience method to stop all streams (useful on shutdown)
    public void stopAllStreams() {
        for (String rid : new ArrayList<>(runningStreams.keySet())) {
            stopStreamGraceful(rid);
        }
    }

    // small test helper
    public boolean isStreaming(String roundId) {
        return runningStreams.containsKey(roundId);
    }
}

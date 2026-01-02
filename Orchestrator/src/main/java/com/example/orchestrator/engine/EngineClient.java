
// EngineClient.java
package com.example.orchestrator.engine;

import com.example.orchestrator.services.classificationModule.model.EngineLine;
import com.example.orchestrator.services.classificationModule.model.EvaluatedPosition;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;

@Component
@Slf4j
public class EngineClient {

    private final RestTemplate engineRestTemplate;
    private final String engineBaseUrl;
    private final ObjectMapper mapper;
    private final ThreadPoolTaskExecutor executor;

    private final Semaphore engineSemaphore;

    public EngineClient(
            @Qualifier("engineRestTemplate") RestTemplate engineRestTemplate,
            @Value("${engine-service.base-url:http://localhost:8083/internal/engine}") String engineBaseUrl,
            ObjectMapper mapper,
            @Qualifier("workerExecutor") ThreadPoolTaskExecutor executor,
            @Qualifier("engineSemaphore")  Semaphore engineSemaphore
    ) {
        this.engineRestTemplate = engineRestTemplate;
        this.engineBaseUrl = engineBaseUrl;
        this.mapper = mapper;
        this.executor = executor;
        this.engineSemaphore = engineSemaphore;
    }

    public CompletableFuture<EvaluatedPosition> evaluatePosition(
            String fen,
            String gameId,
            int moveIndex
    ) {
        return CompletableFuture.supplyAsync(() -> {

            boolean acquired = false;
            try {
                engineSemaphore.acquire();
                acquired = true;

                Map<String, Object> req = Map.of("fen", fen);
                HttpEntity<Map<String, Object>> entity = new HttpEntity<>(req);

//                ResponseEntity<Map> resp =
//                        engineRestTemplate.postForEntity(engineBaseUrl, entity, Map.class);
//
//                if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
//                    throw new RuntimeException("Engine returned non-2xx");
//                }
//
//                Map body = resp.getBody();
//                String respFen = body.getOrDefault("fen", fen).toString();
//                String worker = body.getOrDefault("worker", "engine").toString();
//
//                Object linesObj = body.get("topLines");
//                if (linesObj == null) linesObj = body.get("lines");
//
//                List<EngineLine> topLines = Collections.emptyList();
//                if (linesObj != null) {
//                    topLines = mapper.convertValue(
//                            linesObj,
//                            new TypeReference<List<EngineLine>>() {}
//                    );
//                }
//
//                return new EvaluatedPosition(respFen, null, topLines, worker);

                ResponseEntity<EngineLine[]> resp =
                        engineRestTemplate.postForEntity(engineBaseUrl, entity, EngineLine[].class);

                EngineLine[] lines = resp.getBody();
                List<EngineLine> topLines =
                        lines == null ? Collections.emptyList() : Arrays.asList(lines);
                EvaluatedPosition res = new EvaluatedPosition(fen, null, topLines, "engine");
                log.debug("Evaluated position: {}", res);
                return res;

            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted waiting for engine permit", ie);
            } catch (Exception e) {
                log.warn("Engine call failed: {}", e.getMessage());
                return new EvaluatedPosition(fen, null, Collections.emptyList(), "engine-fallback");
            } finally {
                if (acquired) {
                    engineSemaphore.release();
                }
            }

        }, executor);
    }
}

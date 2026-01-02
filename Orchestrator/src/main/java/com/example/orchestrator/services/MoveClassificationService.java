package com.example.orchestrator.services;

import com.example.orchestrator.DTO.EngineLine;
import com.example.orchestrator.services.classificationModule.ChessAnalyzer;
import com.example.orchestrator.services.classificationModule.classification.Classification;
import com.example.orchestrator.services.classificationModule.model.EvaluatedPosition;
import com.example.orchestrator.services.pgn_parser.GameState;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MoveClassificationService {

    private final GameStateStore gameStateStore;
    private final ObjectMapper objectMapper;
    private final ChessAnalyzer chessAnalyzer;

    private static final Duration EVAL_TTL = Duration.ofHours(8);

    /**
     * new signature: include played SAN/UCI
     */
    public void classifyAndPersist(String roundId, String gameId,
                                   GameState state,
                                   String playedSan,
                                   String playedUci,
                                   List<EngineLine> engineLines) {
        int moveIndex = state.getMoveCount(); // 1-based index after apply

        int lastEngine = gameStateStore.readEngineLast(roundId, gameId);
        if (lastEngine >= moveIndex) {
            log.info("Already engine-processed move {} for {}/{}", moveIndex, roundId, gameId);
            return;
        }

        // map engine lines
        List<com.example.orchestrator.services.classificationModule.model.EngineLine> topLines =
                engineLines == null
                        ? List.of()
                        : engineLines.stream()
                        .map(this::convertDtoToTargetEngineLine)
                        .collect(Collectors.toList());

        EvaluatedPosition current =
                new EvaluatedPosition(
                        state.getBoard().getFen(),
                        null,
                        topLines,
                        "engine"
                );

        // persist played SAN (lightweight)
        gameStateStore.savePlayedMoveSan(roundId, gameId, moveIndex, playedSan, EVAL_TTL);

        // read previous evaluated position at moveIndex - 1
        EvaluatedPosition previous = null;
        if (moveIndex > 1) {
            Optional<EvaluatedPosition> prevOpt = gameStateStore.readEvaluatedPosition(roundId, gameId, moveIndex - 1);
            previous = prevOpt.orElse(null);
        }

        try {
            if (previous == null) {
                log.info("No previous evaluated position for {}/{} move={} -> persisting current only", roundId, gameId, moveIndex);
                gameStateStore.saveEvaluatedPosition(roundId, gameId, current, moveIndex, EVAL_TTL);
                gameStateStore.setEngineLast(roundId, gameId, moveIndex, EVAL_TTL);
                return;
            }

            Classification classification = chessAnalyzer.classifyMove(current, previous);
            log.info("Classification for {}/{} move {} => {}", roundId, gameId, moveIndex, classification);
            current.setClassification(classification);

            gameStateStore.saveEvaluatedPosition(roundId, gameId, current, moveIndex, EVAL_TTL);
            gameStateStore.setEngineLast(roundId, gameId, moveIndex, EVAL_TTL);

            log.info("Classified and persisted evaluated position for {}/{} move={}", roundId, gameId, moveIndex);

        } catch (Exception ex) {
            log.error("Classification failed for {}/{} move={}: {}", roundId, gameId, moveIndex, ex.getMessage(), ex);
        }
    }

    private com.example.orchestrator.services.classificationModule.model.EngineLine convertDtoToTargetEngineLine(EngineLine dto) {
        Map<String, Object> map = objectMapper.convertValue(dto, new TypeReference<Map<String, Object>>() {});
        if (map.containsKey("moveUci") && !map.containsKey("moveUCI")) {
            map.put("moveUCI", map.get("moveUci"));
        }
        if (map.containsKey("moveSan") && !map.containsKey("moveSAN")) {
            map.put("moveSAN", map.get("moveSan"));
        }
        return objectMapper.convertValue(map, com.example.orchestrator.services.classificationModule.model.EngineLine.class);
    }
}



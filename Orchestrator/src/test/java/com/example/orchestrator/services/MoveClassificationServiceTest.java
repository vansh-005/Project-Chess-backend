// src/test/java/com/example/orchestrator/services/MoveClassificationServiceTest.java
package com.example.orchestrator.services;

import com.example.orchestrator.services.classificationModule.ChessAnalyzer;
import com.example.orchestrator.services.classificationModule.classification.Classification;
import com.example.orchestrator.services.classificationModule.model.EvaluatedPosition;
import com.example.orchestrator.services.pgn_parser.GameState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.bhlangonijr.chesslib.Board;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class MoveClassificationServiceTest {

    @Mock GameStateStore gameStateStore;
    // Use a real ObjectMapper to avoid mapping complexity
    ObjectMapper objectMapper = new ObjectMapper();
    @Mock ChessAnalyzer chessAnalyzer;

    @InjectMocks
    MoveClassificationService service;

    @BeforeEach
    void init() {
        service = new MoveClassificationService(gameStateStore, objectMapper, chessAnalyzer);
    }

    @Test
    void whenPreviousExists_thenClassificationIsSavedAndEngineLastIsUpdated() throws Exception {
        String round = "R1";
        String game = "g1";

        // state: assume we have applied 2 moves already, so moveIndex == 2
        Board board = new Board();
        // board default initial position is OK for test
        GameState state = new GameState(board, 2);

        // create a previous EvaluatedPosition at moveIndex-1 (1)
        EvaluatedPosition prev = new EvaluatedPosition("startfen", null, List.of(), "engine");
        when(gameStateStore.readEvaluatedPosition(round, game, 1)).thenReturn(Optional.of(prev));

        // ensure no engineLast >= moveIndex
        when(gameStateStore.readEngineLast(round, game)).thenReturn(0);

        // mock that analyzer returns some classification (we don't need real enum)
        Classification mockClass = mock(Classification.class);
        when(chessAnalyzer.classifyMove(any(EvaluatedPosition.class), any(EvaluatedPosition.class))).thenReturn(mockClass);

        // call with engineLines == null (safe path)
        service.classifyAndPersist(round, game, state, /*playedSan*/ "e4", /*playedUci*/ "e2e4", /*engineLines*/ null);

        // verify classifier invoked
        verify(chessAnalyzer, times(1)).classifyMove(any(EvaluatedPosition.class), eq(prev));

        // verify saveEvaluatedPosition called with moveIndex = 2
        verify(gameStateStore, times(1)).saveEvaluatedPosition(eq(round), eq(game), any(EvaluatedPosition.class), eq(2), any(Duration.class));
        // verify engineLast updated
        verify(gameStateStore, times(1)).setEngineLast(eq(round), eq(game), eq(2), any(Duration.class));
    }

    @Test
    void whenPreviousMissing_thenPersistCurrentOnlyAndDontCallClassifier() {
        String round = "R1";
        String game = "g2";

        Board board = new Board();
        GameState state = new GameState(board, 1);

        when(gameStateStore.readEvaluatedPosition(round, game, 0)).thenReturn(Optional.empty());
        when(gameStateStore.readEngineLast(round, game)).thenReturn(0);

        service.classifyAndPersist(round, game, state, "e4", "e2e4", null);

        // classifier should not be invoked
        verify(chessAnalyzer, never()).classifyMove(any(), any());
        // persisted current (moveIndex=1)
        verify(gameStateStore, times(1)).saveEvaluatedPosition(eq(round), eq(game), any(EvaluatedPosition.class), eq(1), any(Duration.class));
        verify(gameStateStore, times(1)).setEngineLast(eq(round), eq(game), eq(1), any(Duration.class));
    }
}

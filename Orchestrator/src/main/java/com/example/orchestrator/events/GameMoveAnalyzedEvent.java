package com.example.orchestrator.events;


import com.example.orchestrator.services.classificationModule.classification.Classification;
import com.example.orchestrator.services.classificationModule.model.EngineLine;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
public class GameMoveAnalyzedEvent {
    private String gameId;
    private int moveNumber;           // half-move index
    private String uci;               // e.g. e2e4
    private String san;               // e.g. e4 or Nf3
    private String fenAfter;
    private Classification classification;
//    private List<EngineLine> topLines; // optional
    private Double evalCp;
    private Integer evalMate;
    private Integer depth;
    private String engineName;
    private String engineVersion;
    private Instant occurredAt;

    @Override
    public String toString() {
        return "GameMoveAnalyzedEvent{" +
                "gameId='" + gameId + '\'' +
                ", moveNumber=" + moveNumber +
                ", uci='" + uci + '\'' +
                ", san='" + san + '\'' +
                ", classification=" + classification +
                ", evalCp=" + evalCp +
                ", evalMate=" + evalMate +
                ", depth=" + depth +
                ", engine='" + engineName + '\'' +
                ", occurredAt=" + occurredAt +
                '}';
    }
}

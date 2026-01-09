package com.example.cds.DTOs;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class WsGameMoveDto {
    private String gameId;
    private String roundId;
    private int moveNumber;
    private String san;
    private String uci;
    private String fenAfter;
    private Double evalCp;
    private String classification;
    private Instant occurredAt;
}

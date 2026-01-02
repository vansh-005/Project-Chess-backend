package com.example.orchestrator.services.classificationModule.model;

//package com.chess.analysis.model;

import lombok.NoArgsConstructor;

// ========== Move.java ==========
@NoArgsConstructor
public class Move {
    private String san;
    private String uci;

    public Move(String san, String uci) {
        this.san = san;
        this.uci = uci;
    }

    public String getSan() { return san; }
    public void setSan(String san) { this.san = san; }
    public String getUci() { return uci; }
    public void setUci(String uci) { this.uci = uci; }
}

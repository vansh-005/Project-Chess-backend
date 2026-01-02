package com.example.orchestrator.services.pgn_parser;

public final class ParsedMove {

    private final String san;
    private final String uci; // may be null

    public ParsedMove(String san, String uci) {
        this.san = san;
        this.uci = uci;
    }

    public String getSan() {
        return san;
    }

    public String getUci() {
        return uci;
    }

    @Override
    public String toString() {
        return uci == null
                ? "Move[san=" + san + "]"
                : "Move[san=" + san + ", uci=" + uci + "]";
    }
}

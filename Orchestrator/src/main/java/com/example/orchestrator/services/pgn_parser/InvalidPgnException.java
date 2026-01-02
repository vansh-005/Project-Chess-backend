package com.example.orchestrator.services.pgn_parser;

public class InvalidPgnException extends RuntimeException {
    public InvalidPgnException(String message) {
        super(message);
    }
}

package com.example.orchestrator.pgn;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.move.Move;
import com.github.bhlangonijr.chesslib.move.MoveList;
import com.github.bhlangonijr.chesslib.pgn.PgnHolder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class PgnHelper {

    /**
     * Parse the PGN and return a MoveList.
     */
    public MoveList parseMoves(String rawPgn) {
        try {
            Path tempFile = Files.createTempFile("game-", ".pgn");
            Files.writeString(tempFile, rawPgn);

            PgnHolder holder = new PgnHolder(tempFile.toString());
            holder.loadPgn();

            if (holder.getGames().isEmpty()) {
                throw new IllegalArgumentException("Invalid PGN");
            }

            return holder.getGames().get(0).getHalfMoves();

        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse PGN", e);
        }
    }

    /**
     * Return fen for moveIndex (1-based). If moveIndex == 0 returns startpos fen.
     */
    public String fenForMove(String rawPgn, int moveIndex) {
        MoveList moves = parseMoves(rawPgn);
        Board board = new Board();

        if (moveIndex <= 0) {
            return board.getFen();
        }

        int applied = 0;
        for (Move m : moves) {
            if (!board.isMoveLegal(m, true)) {
                throw new IllegalArgumentException("Illegal move while computing fen at move " + (applied + 1));
            }

            // apply the move to advance the board
            board.doMove(m);
            applied++;

            if (applied == moveIndex) {
                return board.getFen();
            }
        }

        throw new IllegalArgumentException("Requested move index > moves in PGN (requested=" + moveIndex + ", available=" + moves.size() + ")");
    }

    public int countMoves(String rawPgn) {
        MoveList moves = parseMoves(rawPgn);
        return moves.size();
    }

    /**
     * Return the UCI string for a 1-based half-move index.
     * Example: 1 -> first half-move, 2 -> second half-move, etc.
     * Returns null if move can't be resolved.
     */

    public String uciForHalfMove(String rawPgn, int halfMoveIndex) {
        try {
            MoveList moves = parseMoves(rawPgn);
            if (halfMoveIndex <= 0 || halfMoveIndex > moves.size()) return null;
            // MoveList is 0-based
            com.github.bhlangonijr.chesslib.move.Move m = moves.get(halfMoveIndex - 1);
            // chesslib move toString often yields algebraic; to get UCI combine from/to squares:
            // fallback: return move.getSan(); // if UCI unavailable, return SAN
            try {
                String from = m.getFrom().toString(); // may be "e2"
                String to = m.getTo().toString();     // may be "e4"
                String promotion = m.getPromotion() == null ? "" : m.getPromotion().toString().toLowerCase();
                return from + to + promotion; // e2e4 or e7e8q
            } catch (Throwable t) {
                // fallback to whatever string representation is available
                return m.toString();
            }
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * Return SAN (human readable) for a half-move index, if possible.
     */
    public String sanForHalfMove(String rawPgn, int halfMoveIndex) {
        try {
            MoveList moves = parseMoves(rawPgn);
            if (halfMoveIndex <= 0 || halfMoveIndex > moves.size()) return null;
            com.github.bhlangonijr.chesslib.move.Move m = moves.get(halfMoveIndex - 1);
            try {
                // chesslib Move has getSan() on some versions; fallback to toString
                return m.getSan();
            } catch (Throwable ignored) {
                return m.toString();
            }
        } catch (Exception ex) {
            return null;
        }

    }
}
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
}

package com.example.cds.service;

import com.example.cds.entities.Game;
import com.example.cds.entities.Round;
import com.example.cds.enums.State;
import com.example.cds.repositories.GameRepository;
import com.example.cds.repositories.RoundRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RoundService {

    private final RoundRepository roundRepository;
    private final GameRepository gameRepository;

    public Round getRound(Long roundId) {
        return roundRepository.findById(roundId)
                .orElseThrow(() -> new RuntimeException("Round not found"));
    }

    public Page<Round> getLiveRounds(Pageable pageable) {
        return roundRepository.findByStateIn(
                List.of(State.LIVE),
                pageable
        );
    }

    public Page<Game> getRoundGames(Long roundId, Pageable pageable) {
        return gameRepository.findByRoundId(roundId, pageable);
    }
}

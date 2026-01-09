package com.example.cds.repositories;

import com.example.cds.entities.Game;
import com.example.cds.entities.Round;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long> {

    Page<Game> findByRoundId(Long roundId, Pageable pageable);
    boolean existsByRoundAndLichessGameUrl(Round round, String lichessGameUrl);
    Optional<Game> findByLichessGameUrl(String lichessGameUrl);
}

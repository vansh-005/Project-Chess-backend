package com.example.cds.repositories;

import com.example.cds.entities.Move;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MoveRepository extends JpaRepository<Move, Long> {
    boolean existsByGameIdAndMoveNumber(String gameId, Integer moveNumber);
    Optional<Move> findByGameIdAndMoveNumber(String gameId, Integer moveNumber);

}
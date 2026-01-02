package com.example.cds.repositories;

import com.example.cds.entities.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player,Long> {

    Optional<Player> findByFideId(String fideId);

    Optional<Player> findByLichessPlayerName(String lichessPlayerName);


}

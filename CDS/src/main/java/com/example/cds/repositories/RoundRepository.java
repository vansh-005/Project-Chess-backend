package com.example.cds.repositories;

import com.example.cds.entities.Round;
import com.example.cds.enums.State;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RoundRepository extends JpaRepository<Round, Long> {

    List<Round> findByTournamentId(Long id);
    // SELECT * FROM rounds WHERE tournament_id = ?

    Page<Round> findByStateIn(List<State> states, Pageable pageable);

    Optional<Round> findByLichessId(String lichessId);

    @Modifying
    @Query("""
        UPDATE Round r
        SET r.state = com.example.cds.enums.State.LIVE
        WHERE r.lichessId = :lichessId
            AND r.state = com.example.cds.enums.State.UPCOMING
    """)
    int markLiveIfNotLive(@Param("lichessId") String lichessId);

}

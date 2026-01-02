package com.example.cds.repositories;

import com.example.cds.entities.Tournament;
import com.example.cds.enums.State;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {

    List<Tournament> findByStateInAndStartsAtBetween(List<State> states, Instant
            start, Instant end);
    // Add index and pageble
//    List<Tournament> findByStateIn(List<State> states, Sort sort);

    Page<Tournament> findByStateIn(
            List<State> states,
            Pageable pageable
    );
    Optional<Tournament> findByLichessId(String lichessId);


}

//
//Page<Tournament> page =
//        tournamentRepository.findByStateIn(
//                List.of(State.UPCOMING, State.LIVE),
//                PageRequest.of(
//                        0,
//                        20,
//                        Sort.by("startsAt").ascending()
//                )
//        );

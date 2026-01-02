package com.example.orchestrator.lichess;

import com.example.orchestrator.DTO.LichessPlayer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
public class LichessPlayerClient implements PlayerClient {

    @Qualifier("lichessRestTemplate")
    private final RestTemplate lichessRestTemplate;

    @Value("${lichess.players-url}")
    private String lichessPlayersUrl;

    @Override
    public List<LichessPlayer> getTournamentPlayers(String tournamentId) {
        String url = lichessPlayersUrl + "/" + tournamentId + "/players";

        LichessPlayer[] response = lichessRestTemplate.getForObject(url, LichessPlayer[].class);
        return response == null ? List.of() : Arrays.asList(response);
    }
}


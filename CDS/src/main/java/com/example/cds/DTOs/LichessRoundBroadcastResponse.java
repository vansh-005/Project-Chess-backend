package com.example.cds.DTOs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class LichessRoundBroadcastResponse {

    private RoundDto round;
    private TourDto tour;
    private StudyDto study;
    private List<GameDto> games;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RoundDto {
        private String id;
        private String name;
        private Boolean ongoing;
        private Long startsAt;
        private String url;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TourDto {
        private String id;
        private String name;
        private String url;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StudyDto {
        private Boolean writeable;
    }
}

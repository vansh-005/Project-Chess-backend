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
        private String slug;
        private InfoDto info;
        private Long createdAt;       // epoch millis
        private String url;
        private Integer tier;
        private List<Long> dates;     // epoch millis (start dates)
        private String image;
        private String description;

    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StudyDto {
        private Boolean writeable;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InfoDto {
        private String format;
        private String tc;         // "90+30" etc. -> timeControl
        private String fideTc;
        private String location;
        private String timeZone;
        private String players;
        private String website;
        private String standings;
    }

}

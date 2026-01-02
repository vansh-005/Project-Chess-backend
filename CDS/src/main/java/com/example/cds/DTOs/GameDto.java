package com.example.cds.DTOs;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class GameDto {

    private String id;
    private String name;
    private String status;
    private List<PlayerDto> players;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PlayerDto {
        private String name;
        private Integer rating;
        private String title;
        private Integer fideId;
        private String fed;
    }
}

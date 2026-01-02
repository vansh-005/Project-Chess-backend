package com.example.orchestrator.DTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class Round {
    private String id;
    private String name;
    private Long startsAt;
    private Boolean ongoing;
    private boolean rated;
    private String url;
}

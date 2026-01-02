package com.example.orchestrator.DTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ActiveBroadcast {
    private Tour tour;
    private Round round;
    private String group;
}

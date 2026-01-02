package com.example.orchestrator.DTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;


@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class Tour {
    private String id;
    private String name;
//    private String tier;
    private String url;
}

package com.example.orchestrator.services.classificationModule.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EngineLine {
    private int id;
    private int depth;
    private Evaluation evaluation;

    @JsonProperty("moveUci")
    private String moveUCI;

    @JsonProperty("moveSan")
    private String moveSAN;

    public EngineLine(int id, int depth, Evaluation evaluation,String moveUCI) {
        this.id = id;
        this.depth = depth;
        this.evaluation = evaluation;
        this.moveUCI = moveUCI;
    }

}

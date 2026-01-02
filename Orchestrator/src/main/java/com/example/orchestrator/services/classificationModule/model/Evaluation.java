package com.example.orchestrator.services.classificationModule.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Evaluation {
    private boolean mate;
    private double value;

    public Evaluation(boolean mate, double value) {
        this.mate = mate;
        this.value = value;
    }

    public boolean isMate() { return mate; }
    public void setMate(boolean mate) { this.mate = mate; }
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }
}

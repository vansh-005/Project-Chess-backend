package com.example.orchestrator.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class EngineLine {
    private int id;
    private int depth;
    private Evaluation evaluation;

    // match JSON "moveUci"
    @JsonProperty("moveUci")
    private String moveUci;

    @JsonProperty("moveSan")
    private String moveSan;

    public EngineLine() { }

    public EngineLine(int id, int depth, Evaluation evaluation, String moveUci) {
        this.id = id;
        this.depth = depth;
        this.evaluation = evaluation;
        this.moveUci = moveUci;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getDepth() { return depth; }
    public void setDepth(int depth) { this.depth = depth; }
    public Evaluation getEvaluation() { return evaluation; }
    public void setEvaluation(Evaluation evaluation) { this.evaluation = evaluation; }
    public String getMoveUci() { return moveUci; }
    public void setMoveUci(String moveUci) { this.moveUci = moveUci; }
    public String getMoveSan() { return moveSan; }
    public void setMoveSan(String moveSan) { this.moveSan = moveSan; }
}


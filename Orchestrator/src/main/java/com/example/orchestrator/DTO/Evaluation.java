package com.example.orchestrator.DTO;

import lombok.Data;

@Data
public class Evaluation {
    private String type; // "cp" or maybe "mate"
    private int value;

    public Evaluation() { }

    public Evaluation(String type, int value) {
        this.type = type;
        this.value = value;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public int getValue() { return value; }
    public void setValue(int value) { this.value = value; }
}

package com.example.engineservice.controller;


import com.example.engineservice.DTO.EvaluateRequest;
import com.example.engineservice.engine_annotation.Evaluation;
import com.example.engineservice.engine_annotation.EvaluationService;
import com.example.engineservice.engine_annotation.TopLine;
import com.example.engineservice.services.EngineService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/engine")
public class EngineController {
    private static final Logger log = LoggerFactory.getLogger(EngineController.class);
    private final EvaluationService evaluationService;
    @PostMapping

    public ResponseEntity<List<TopLine>> doEngineAnalysis(@RequestBody EvaluateRequest req) {
        log.info("Incoming request: {}", req);
        return ResponseEntity.ok(evaluationService.evaluatePosition(req.fen()));
    }
}

package com.example.engineservice.engine_annotation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

// this is the main service
@Service
@RequiredArgsConstructor
public class EvaluationService {

    private final StockfishEnginePool pool;



    public List<TopLine> evaluatePosition(String fen) {
        StockfishEngine engine = null;
        try {
            engine = pool.borrow();
            return engine.evaluate(fen, 18, 3);
        } catch (InterruptedException e) {
            throw new EngineException("Interrupted");
        } finally {
            if (engine != null) pool.release(engine);
        }
    }
}

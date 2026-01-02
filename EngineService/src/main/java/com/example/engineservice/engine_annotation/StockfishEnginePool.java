package com.example.engineservice.engine_annotation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

// this is the connection pool
@Component
public class StockfishEnginePool {

    private final BlockingQueue<StockfishEngine> pool;

//    private int size;
//    private String path;

    public StockfishEnginePool(
            @Value("${engine.pool.size}") int size,
            @Value("${engine.binary.path}") String path
    ) {
        pool = new ArrayBlockingQueue<>(size);
        for (int i = 0; i < size; i++) {
            pool.add(new StockfishEngine(path));
        }
    }

    public StockfishEngine borrow() throws InterruptedException {
        StockfishEngine engine = pool.take();
        if (!engine.isAlive()) {
            return new StockfishEngine("stockfish");
        }
        return engine;
    }

    public void release(StockfishEngine engine) {
        pool.offer(engine);
    }
}

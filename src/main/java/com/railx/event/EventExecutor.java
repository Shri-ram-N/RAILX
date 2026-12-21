package com.railx.event;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class EventExecutor implements AutoCloseable{
    private final ExecutorService exec;

    public EventExecutor() {
        this.exec = Executors.newFixedThreadPool(2);
    }

    public void execute(Runnable task){
        Objects.requireNonNull(task, "Task cannot be null");
        exec.execute(task);
    }

    @Override
    public void close(){
        exec.shutdown();

        try {
            if (!exec.awaitTermination(10, TimeUnit.SECONDS)){
                exec.shutdownNow();
            }
        } 
        catch (InterruptedException e) {
            exec.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
}

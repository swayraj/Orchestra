package com.orchestra.saga;

import com.orchestra.saga.model.SagaTransaction;
import com.orchestra.saga.model.TransactionStatus;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SagaOrchestratorTest {

    @Test
    void testExecuteSaga_AllStepsSucceed_ReturnsCompleted() throws ExecutionException, InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        SagaOrchestrator orchestrator = new SagaOrchestrator(executor);

        SagaTransaction result = orchestrator.executeSaga().get();

        assertEquals(TransactionStatus.COMPLETED, result.getStatus());
        assertTrue(result.getSteps().containsKey("payment"));
        assertTrue(result.getSteps().containsKey("inventory"));
        assertTrue(result.getSteps().containsKey("fulfillment"));
        assertEquals(3, result.getToCompensate().size());

        executor.shutdown();
    }
}
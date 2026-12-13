package com.orchestra.saga;

import com.orchestra.saga.model.CompensationAction;
import com.orchestra.saga.model.SagaTransaction;
import com.orchestra.saga.model.StepResult;
import com.orchestra.saga.model.TransactionStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Component
public class SagaOrchestrator {

    private final ExecutorService executor;

    public SagaOrchestrator(ExecutorService sagaExecutor) {
        this.executor = sagaExecutor;
    }

    public CompletableFuture<SagaTransaction> executeSaga() {
        SagaTransaction transaction = new SagaTransaction(UUID.randomUUID().toString());

        return CompletableFuture
                .supplyAsync(() -> chargePayment(transaction), executor)
                .thenCompose(this::reserveInventory)
                .thenCompose(this::createShipment)
                .handle((result, failure) -> {
                    transaction.setStatus(failure == null ? TransactionStatus.COMPLETED : TransactionStatus.FAILED);
                    return transaction;
                });
    }

    private SagaTransaction chargePayment(SagaTransaction transaction) {
        // STUB: Day 3 replaces this with a real HTTP call to the Payment service
        transaction.recordStep("payment", StepResult.success("stub: charged"));
        transaction.queueCompensation(new CompensationAction("payment", "refund charge"));
        return transaction;
    }

    private CompletableFuture<SagaTransaction> reserveInventory(SagaTransaction transaction) {
        return CompletableFuture.supplyAsync(() -> {
            // STUB: Day 3 replaces this with a real HTTP call to the Inventory service
            transaction.recordStep("inventory", StepResult.success("stub: reserved"));
            transaction.queueCompensation(new CompensationAction("inventory", "restore stock"));
            return transaction;
        }, executor);
    }

    private CompletableFuture<SagaTransaction> createShipment(SagaTransaction transaction) {
        return CompletableFuture.supplyAsync(() -> {
            // STUB: Day 4 replaces this with a real HTTP call to the Fulfillment service
            transaction.recordStep("fulfillment", StepResult.success("stub: shipped"));
            transaction.queueCompensation(new CompensationAction("fulfillment", "cancel shipment"));
            return transaction;
        }, executor);
    }
}
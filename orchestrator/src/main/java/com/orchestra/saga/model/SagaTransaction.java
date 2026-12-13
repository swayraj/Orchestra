package com.orchestra.saga.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SagaTransaction {

    private String transactionId;
    private TransactionStatus status;
    private LocalDateTime createdAt;
    private Map<String, StepResult> steps;
    private List<CompensationAction> toCompensate;
    private int version;

    public SagaTransaction(String transactionId) {
        this.transactionId = transactionId;
        this.status = TransactionStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.steps = new HashMap<>();
        this.toCompensate = new ArrayList<>();
        this.version = 0;
    }

    // Copy constructor - used to build the "next version" of a transaction
    // before writing it to DynamoDB, instead of mutating the original in place.
    public SagaTransaction(SagaTransaction other) {
        this.transactionId = other.transactionId;
        this.status = other.status;
        this.createdAt = other.createdAt;
        this.steps = new HashMap<>(other.steps);
        this.toCompensate = new ArrayList<>(other.toCompensate);
        this.version = other.version;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Map<String, StepResult> getSteps() {
        return steps;
    }

    public void recordStep(String stepName, StepResult result) {
        steps.put(stepName, result);
    }

    public List<CompensationAction> getToCompensate() {
        return toCompensate;
    }

    public void queueCompensation(CompensationAction action) {
        toCompensate.add(action);
    }

    public int getVersion() {
        return version;
    }

    public void incrementVersion() {
        version++;
    }
}
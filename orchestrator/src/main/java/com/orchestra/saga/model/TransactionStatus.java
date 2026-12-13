package com.orchestra.saga.model;

public enum TransactionStatus {
    PENDING,
    COMPENSATING,
    COMPLETED,
    FAILED
}
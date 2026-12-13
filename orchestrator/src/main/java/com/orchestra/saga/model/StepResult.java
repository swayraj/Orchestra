package com.orchestra.saga.model;

import java.time.LocalDateTime;

public class StepResult {

    private final boolean success;
    private final String message;
    private final LocalDateTime completedAt;

    private StepResult(boolean success, String message) {
        this.success = success;
        this.message = message;
        this.completedAt = LocalDateTime.now();
    }

    public static StepResult success(String message) {
        return new StepResult(true, message);
    }

    public static StepResult failure(String message) {
        return new StepResult(false, message);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
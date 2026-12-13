package com.orchestra.saga.model;

public class CompensationAction {

    private final String stepName;
    private final String description;

    public CompensationAction(String stepName, String description) {
        this.stepName = stepName;
        this.description = description;
    }

    public String getStepName() {
        return stepName;
    }

    public String getDescription() {
        return description;
    }
}
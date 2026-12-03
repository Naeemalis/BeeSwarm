package com.naeemsoft.beeswarm.domain;

import java.util.Objects;

/** A centrally-issued work requirement; demand and safety values are normalized to [0,1]. */
public record TaskDemand(String taskId, DroneRole requiredRole, double demandLevel, double safetyLevel) {
    public TaskDemand {
        Objects.requireNonNull(taskId);
        Objects.requireNonNull(requiredRole);
        if (taskId.isBlank() || demandLevel < 0 || demandLevel > 1 || safetyLevel < 0 || safetyLevel > 1) {
            throw new IllegalArgumentException("Invalid task demand");
        }
    }
}

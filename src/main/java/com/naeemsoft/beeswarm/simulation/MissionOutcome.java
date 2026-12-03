package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.Objects;

/** Immutable task-to-flight outcome snapshot. */
public record MissionOutcome(String taskId, String droneId, String groupId, String sourceId,
                             ResourceType resourceType, MissionOutcomeStatus status,
                             String detail, long launchedAtTick, long observedAtTick,
                             double collectedQuantity, double deliveredQuantity,
                             double distanceTravelled, double energySpent) {
    public MissionOutcome {
        Objects.requireNonNull(taskId);
        Objects.requireNonNull(droneId);
        Objects.requireNonNull(resourceType);
        Objects.requireNonNull(status);
        Objects.requireNonNull(detail);
        if (taskId.isBlank() || droneId.isBlank() || detail.isBlank()
                || launchedAtTick < 0 || observedAtTick < launchedAtTick
                || !finiteNonNegative(collectedQuantity) || !finiteNonNegative(deliveredQuantity)
                || !finiteNonNegative(distanceTravelled) || !finiteNonNegative(energySpent)
                || (status != MissionOutcomeStatus.COMPLETED && deliveredQuantity > 1e-9)) {
            throw new IllegalArgumentException("Invalid mission outcome snapshot");
        }
    }

    private static boolean finiteNonNegative(double value) {
        return Double.isFinite(value) && value >= 0;
    }
}

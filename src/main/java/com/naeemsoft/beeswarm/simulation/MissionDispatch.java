package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.Objects;

/** Outcome of attempting to bind one allocated work item to a real resource patch. */
public record MissionDispatch(String taskId, String droneId, ResourceType resourceType,
                              String sourceId, boolean launched, String detail) {
    public MissionDispatch {
        Objects.requireNonNull(taskId);
        Objects.requireNonNull(droneId);
        Objects.requireNonNull(resourceType);
        Objects.requireNonNull(detail);
        if (taskId.isBlank() || droneId.isBlank() || detail.isBlank()
                || (launched && (sourceId == null || sourceId.isBlank()))) {
            throw new IllegalArgumentException("Invalid mission dispatch outcome");
        }
    }
}

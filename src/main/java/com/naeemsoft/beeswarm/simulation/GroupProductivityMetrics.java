package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.Map;

/** Delivered-resource and mission reliability metrics for one dynamic group. */
public record GroupProductivityMetrics(String groupId, int missionCount, int completedMissions,
                                       int abortedMissions, int rejectedDispatches,
                                       double successRate, double deliveredQuantity,
                                       double energySpent,
                                       Map<ResourceType, Double> deliveredByResource) {
    public GroupProductivityMetrics {
        deliveredByResource = Map.copyOf(deliveredByResource);
        if (groupId == null || groupId.isBlank() || missionCount < 0 || completedMissions < 0
                || abortedMissions < 0 || rejectedDispatches < 0
                || completedMissions + abortedMissions > missionCount
                || !Double.isFinite(successRate) || successRate < 0 || successRate > 1
                || !Double.isFinite(deliveredQuantity) || deliveredQuantity < 0
                || !Double.isFinite(energySpent) || energySpent < 0) {
            throw new IllegalArgumentException("Invalid group productivity metrics");
        }
    }
}

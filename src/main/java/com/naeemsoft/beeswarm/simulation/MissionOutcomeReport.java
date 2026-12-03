package com.naeemsoft.beeswarm.simulation;

import java.util.List;
import java.util.Map;

/** Immutable colony-wide mission outcomes and per-group productivity. */
public record MissionOutcomeReport(long observedTick, List<MissionOutcome> outcomes,
                                   Map<String, GroupProductivityMetrics> groupMetrics,
                                   int completedMissions, int abortedMissions,
                                   int rejectedDispatches, double deliveredQuantity,
                                   double totalEnergySpent) {
    public MissionOutcomeReport {
        outcomes = List.copyOf(outcomes);
        groupMetrics = Map.copyOf(groupMetrics);
        if (observedTick < 0 || completedMissions < 0 || abortedMissions < 0
                || rejectedDispatches < 0 || !Double.isFinite(deliveredQuantity)
                || deliveredQuantity < 0 || !Double.isFinite(totalEnergySpent)
                || totalEnergySpent < 0) {
            throw new IllegalArgumentException("Invalid mission outcome report");
        }
    }

    public int activeMissions() {
        return (int) outcomes.stream().filter(o -> o.status() == MissionOutcomeStatus.OUTBOUND
                || o.status() == MissionOutcomeStatus.RETURNING).count();
    }
}

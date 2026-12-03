package com.naeemsoft.beeswarm.simulation;

import java.util.List;
import java.util.Objects;

/** Allocation plus the outcome of connecting assigned tasks to flight missions. */
public record OrchestratedWorkCycleResult(SwarmWorkCycleResult workCycle,
                                          List<MissionDispatch> dispatches,
                                          List<FlightMission> launchedMissions) {
    public OrchestratedWorkCycleResult {
        Objects.requireNonNull(workCycle);
        dispatches = List.copyOf(dispatches);
        launchedMissions = List.copyOf(launchedMissions);
        if (dispatches.stream().filter(MissionDispatch::launched).count() != launchedMissions.size()) {
            throw new IllegalArgumentException("Dispatch and launched mission counts do not match");
        }
    }

    public long launchedCount() {
        return dispatches.stream().filter(MissionDispatch::launched).count();
    }

    public long rejectedCount() {
        return dispatches.size() - launchedCount();
    }
}

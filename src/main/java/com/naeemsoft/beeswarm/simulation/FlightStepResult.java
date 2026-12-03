package com.naeemsoft.beeswarm.simulation;

import java.util.List;

/** Snapshot of one global simulation tick. */
public record FlightStepResult(long tick, List<String> movedDroneIds,
                               List<String> heldDroneIds, List<String> completedDroneIds) {
    public FlightStepResult {
        movedDroneIds = List.copyOf(movedDroneIds);
        heldDroneIds = List.copyOf(heldDroneIds);
        completedDroneIds = List.copyOf(completedDroneIds);
    }
}

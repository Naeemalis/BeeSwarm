package com.naeemsoft.beeswarm.simulation;

import java.util.List;

/** Snapshot of recovery attempts across all failed tasks. */
public record RecoveryReport(long observedTick, List<RecoveryAttempt> attempts,
                             int activeRecoveryMissions, int completedRecoveries,
                             int exhaustedTasks) {
    public RecoveryReport {
        attempts = List.copyOf(attempts);
        if (observedTick < 0 || activeRecoveryMissions < 0
                || completedRecoveries < 0 || exhaustedTasks < 0) {
            throw new IllegalArgumentException("Invalid recovery report");
        }
    }
}

package com.naeemsoft.beeswarm.simulation;

/** Task-level state derived from dispatch and flight-engine mission state. */
public enum MissionOutcomeStatus {
    DISPATCH_REJECTED, OUTBOUND, RETURNING, COMPLETED, ABORTED
}

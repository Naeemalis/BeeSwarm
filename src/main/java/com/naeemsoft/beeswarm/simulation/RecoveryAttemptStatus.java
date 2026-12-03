package com.naeemsoft.beeswarm.simulation;

/** Lifecycle of one recovery attempt for a failed collection task. */
public enum RecoveryAttemptStatus {
    LAUNCHED,
    OUTBOUND,
    RETURNING,
    ABORTED,
    COMPLETED
}

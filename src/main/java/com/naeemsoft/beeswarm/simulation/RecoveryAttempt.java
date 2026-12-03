package com.naeemsoft.beeswarm.simulation;

import java.util.Objects;

/** Immutable audit entry for one replacement attempt. */
public record RecoveryAttempt(String taskId, int attemptNumber, String failedDroneId,
                              String replacementDroneId, String sourceId,
                              RecoveryAttemptStatus status, String detail,
                              long recordedAtTick) {
    public RecoveryAttempt {
        Objects.requireNonNull(taskId);
        Objects.requireNonNull(failedDroneId);
        Objects.requireNonNull(status);
        Objects.requireNonNull(detail);
        if (taskId.isBlank() || failedDroneId.isBlank() || attemptNumber < 1
                || recordedAtTick < 0 || detail.isBlank()
                || (status != RecoveryAttemptStatus.ABORTED
                    && status != RecoveryAttemptStatus.COMPLETED
                    && (replacementDroneId == null || replacementDroneId.isBlank()
                        || sourceId == null || sourceId.isBlank()))) {
            throw new IllegalArgumentException("Invalid recovery attempt");
        }
    }
}

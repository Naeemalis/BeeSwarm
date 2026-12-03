package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import java.util.Objects;

/** Latest centrally received drone state; stale telemetry is never treated as current. */
public record DroneTelemetry(String droneId, GeoPoint position, double energy,
                             String operationalState, long reportedAtTick) {
    public DroneTelemetry {
        Objects.requireNonNull(droneId);
        Objects.requireNonNull(position);
        Objects.requireNonNull(operationalState);
        if (droneId.isBlank() || !Double.isFinite(energy) || energy < 0 || energy > 100
                || reportedAtTick < 0) {
            throw new IllegalArgumentException("Invalid drone telemetry");
        }
    }
}

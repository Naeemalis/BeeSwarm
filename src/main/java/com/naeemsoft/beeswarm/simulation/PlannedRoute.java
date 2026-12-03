package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import java.util.List;

/** Terrain-aware route with its geometric distance and weather energy multiplier. */
public record PlannedRoute(List<GeoPoint> waypoints, double distance,
                           double energyMultiplier) {
    public PlannedRoute {
        waypoints = List.copyOf(waypoints);
        if (waypoints.size() < 2 || !Double.isFinite(distance) || distance < 0
                || !Double.isFinite(energyMultiplier) || energyMultiplier < 1) {
            throw new IllegalArgumentException("Invalid planned route");
        }
    }
}

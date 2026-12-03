package com.naeemsoft.beeswarm.simulation;

/**
 * Simplified weather snapshot. Wind components describe the direction the wind blows
 * toward; precipitation is 0..1 and visibility is measured in abstract kilometres.
 */
public record WeatherState(double windX, double windY, double precipitation,
                           double visibilityKm) {
    public WeatherState {
        if (!Double.isFinite(windX) || !Double.isFinite(windY)
                || !Double.isFinite(precipitation) || precipitation < 0 || precipitation > 1
                || !Double.isFinite(visibilityKm) || visibilityKm <= 0) {
            throw new IllegalArgumentException("Invalid weather state");
        }
    }

    public static WeatherState calm() {
        return new WeatherState(0, 0, 0, 100);
    }

    /** Conservative upper bound across all possible route headings in this weather snapshot. */
    public double maximumDirectionalEnergyMultiplier() {
        double windPenalty = 0.30 * Math.min(1.0, Math.hypot(windX, windY));
        double visibilityPenalty = visibilityKm >= 10 ? 0.0
                : Math.min(0.5, (10.0 / visibilityKm - 1.0) * 0.05);
        return 1.0 + windPenalty + (0.25 * precipitation) + visibilityPenalty;
    }

    /** Energy multiplier for a route direction; headwind and poor weather increase cost. */
    public double energyMultiplier(double directionX, double directionY) {
        double length = Math.hypot(directionX, directionY);
        double headwind = 0;
        if (length > 0) {
            double windLength = Math.hypot(windX, windY);
            if (windLength > 0) {
                double alignment = (directionX * windX + directionY * windY)
                        / (length * windLength);
                headwind = Math.max(0, -alignment) * Math.min(1, windLength);
            }
        }
        double visibilityPenalty = visibilityKm >= 10 ? 0.0 : Math.min(0.5, (10.0 / visibilityKm - 1.0) * 0.05);
        return 1.0 + (0.30 * headwind) + (0.25 * precipitation) + visibilityPenalty;
    }
}

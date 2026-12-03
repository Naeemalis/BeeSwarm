package com.naeemsoft.beeswarm.geography;

/** Cartesian simulation coordinate; units are defined by the scenario configuration. */
public record GeoPoint(double x, double y, double elevation) {
    public GeoPoint {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(elevation)) {
            throw new IllegalArgumentException("Coordinates must be finite");
        }
    }

    public double distanceTo(GeoPoint other) {
        double dx = x - other.x();
        double dy = y - other.y();
        double dz = elevation - other.elevation();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}

package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.resources.ResourceType;

/** Desired minimum colony stock levels, expressed in abstract simulation units. */
public record ColonyResourceTargets(double nectar, double pollen, double water) {
    public ColonyResourceTargets {
        if (!valid(nectar) || !valid(pollen) || !valid(water)) {
            throw new IllegalArgumentException("Resource targets must be finite and non-negative");
        }
    }

    public double targetFor(ResourceType type) {
        return switch (type) {
            case NECTAR -> nectar;
            case POLLEN -> pollen;
            case WATER -> water;
            case WAX -> 0.0;
        };
    }

    private static boolean valid(double value) {
        return Double.isFinite(value) && value >= 0;
    }
}

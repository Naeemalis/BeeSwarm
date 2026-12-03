package com.naeemsoft.beeswarm.simulation;

/** Scenario parameters; distance and energy are abstract, consistent simulation units. */
public record SimulationConfig(double energyPerDistanceUnit, double collectionPerTrip,
                               double minimumReturnEnergy, double energyRecoveryPerRestStep) {
    public SimulationConfig {
        if (!Double.isFinite(energyPerDistanceUnit) || energyPerDistanceUnit <= 0
                || !Double.isFinite(collectionPerTrip) || collectionPerTrip <= 0
                || !Double.isFinite(minimumReturnEnergy) || minimumReturnEnergy < 0
                || !Double.isFinite(energyRecoveryPerRestStep) || energyRecoveryPerRestStep < 0) {
            throw new IllegalArgumentException("Invalid simulation configuration");
        }
    }
    public static SimulationConfig defaults() { return new SimulationConfig(0.15, 5.0, 10.0, 8.0); }
}

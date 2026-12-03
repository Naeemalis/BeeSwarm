package com.naeemsoft.beeswarm.domain;

import java.util.Objects;
import java.util.Set;

/** A simulated bee is represented by exactly one drone entity. */
public final class Drone {
    private final String id;
    private LifecycleStage lifecycleStage;
    private int ageDays;
    private double maturity;
    private double energy;
    private OperationalStatus status;
    private final DroneRole primaryRole;
    private DroneRole currentRole;
    private final Set<DroneRole> capabilities;
    private final int experience;
    private final double safetyReadiness;

    public Drone(String id, LifecycleStage lifecycleStage, int ageDays, double maturity,
                 double energy, OperationalStatus status, DroneRole primaryRole,
                 Set<DroneRole> capabilities, int experience, double safetyReadiness) {
        this.id = Objects.requireNonNull(id);
        this.lifecycleStage = Objects.requireNonNull(lifecycleStage);
        this.ageDays = ageDays;
        this.maturity = maturity;
        this.energy = energy;
        this.status = Objects.requireNonNull(status);
        this.primaryRole = Objects.requireNonNull(primaryRole);
        this.currentRole = primaryRole;
        this.capabilities = Set.copyOf(capabilities);
        this.experience = experience;
        this.safetyReadiness = safetyReadiness;
        validate();
    }

    private void validate() {
        if (id.isBlank() || ageDays < 0 || experience < 0 || energy < 0 || energy > 100
                || maturity < 0 || maturity > 1 || safetyReadiness < 0 || safetyReadiness > 1) {
            throw new IllegalArgumentException("Invalid drone attributes for " + id);
        }
    }

    public boolean isOperationalAdult() {
        return lifecycleStage == LifecycleStage.ADULT && maturity >= 1.0
                && status == OperationalStatus.AVAILABLE;
    }

    public boolean canPerform(DroneRole role) { return capabilities.contains(role); }
    public String id() { return id; }
    public LifecycleStage lifecycleStage() { return lifecycleStage; }
    public int ageDays() { return ageDays; }
    public double maturity() { return maturity; }
    public double energy() { return energy; }
    public OperationalStatus status() { return status; }
    public DroneRole primaryRole() { return primaryRole; }
    public DroneRole currentRole() { return currentRole; }
    public Set<DroneRole> capabilities() { return capabilities; }
    public int experience() { return experience; }
    public double safetyReadiness() { return safetyReadiness; }

    public void advanceAge(int days) {
        if (days < 0) throw new IllegalArgumentException("days cannot be negative");
        ageDays += days;
    }

    public void updateLifecycle(LifecycleStage stage, double newMaturity) {
        lifecycleStage = Objects.requireNonNull(stage);
        maturity = newMaturity;
        validate();
    }

    /** Deducts mission energy without allowing a negative battery state. */
    public void consumeEnergy(double amount) {
        if (!Double.isFinite(amount) || amount < 0 || amount > energy) {
            throw new IllegalArgumentException("Insufficient or invalid energy amount");
        }
        energy = Math.max(0, energy - amount);
    }

    public void recoverEnergy(double amount) {
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Invalid recovery amount");
        energy = Math.min(100, energy + amount);
    }

    /** Executes one explicit rest/recovery step for an idle adult drone. */
    public void restAndRecover(double amount) {
        if (status != OperationalStatus.AVAILABLE && status != OperationalStatus.RESTING) {
            throw new IllegalStateException("Only an idle drone can rest");
        }
        status = OperationalStatus.RESTING;
        recoverEnergy(amount);
        status = OperationalStatus.AVAILABLE;
    }

    public void assign(DroneRole role) {
        if (!isOperationalAdult() || !canPerform(role)) throw new IllegalStateException("Drone is not eligible for " + role);
        currentRole = role;
        status = OperationalStatus.ASSIGNED;
    }

    public void releaseAssignment() {
        if (status == OperationalStatus.ASSIGNED) status = OperationalStatus.AVAILABLE;
    }
}

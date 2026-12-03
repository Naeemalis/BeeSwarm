package com.naeemsoft.beeswarm.allocation;

/** Initial tunable weights; these are engineering defaults, not measured biological constants. */
public record AllocationWeights(double demand, double capability, double maturity,
                                double energy, double experience, double safety) {
    public AllocationWeights {
        double sum = demand + capability + maturity + energy + experience + safety;
        if (demand < 0 || capability < 0 || maturity < 0 || energy < 0 || experience < 0 || safety < 0
                || Math.abs(sum - 1.0) > 1e-9) throw new IllegalArgumentException("Weights must be non-negative and sum to 1");
    }
    public static AllocationWeights baseline() { return new AllocationWeights(.25, .20, .15, .15, .10, .15); }
}

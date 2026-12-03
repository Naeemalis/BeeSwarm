package com.naeemsoft.beeswarm.lifecycle;

/** Configurable baseline durations in days; values are simulation assumptions, not biological constants. */
public record LifecycleRules(int eggDays, int larvaDays, int pupaDays, int adultReadinessDays) {
    public LifecycleRules {
        if (eggDays < 1 || larvaDays < 1 || pupaDays < 1 || adultReadinessDays < 0) {
            throw new IllegalArgumentException("Lifecycle durations must be positive (adult readiness may be zero)");
        }
    }
    public static LifecycleRules baseline() { return new LifecycleRules(3, 6, 12, 1); }
    public int adultEmergenceDay() { return eggDays + larvaDays + pupaDays; }
}

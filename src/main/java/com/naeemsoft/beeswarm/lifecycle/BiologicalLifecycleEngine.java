package com.naeemsoft.beeswarm.lifecycle;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.LifecycleStage;

/** Advances development and only marks adults operational after the readiness interval. */
public final class BiologicalLifecycleEngine {
    private final LifecycleRules rules;
    public BiologicalLifecycleEngine(LifecycleRules rules) { this.rules = rules; }

    public void advance(Drone drone, int days) {
        if (days < 0) throw new IllegalArgumentException("days cannot be negative");
        drone.advanceAge(days);
        int age = drone.ageDays();
        if (age < rules.eggDays()) drone.updateLifecycle(LifecycleStage.EGG, 0);
        else if (age < rules.eggDays() + rules.larvaDays()) drone.updateLifecycle(LifecycleStage.LARVA, 0);
        else if (age < rules.adultEmergenceDay()) drone.updateLifecycle(LifecycleStage.PUPA, 0);
        else {
            int adultDays = age - rules.adultEmergenceDay();
            double maturity = rules.adultReadinessDays() == 0 || adultDays >= rules.adultReadinessDays() ? 1.0 : 0.0;
            drone.updateLifecycle(LifecycleStage.ADULT, maturity);
        }
    }
}

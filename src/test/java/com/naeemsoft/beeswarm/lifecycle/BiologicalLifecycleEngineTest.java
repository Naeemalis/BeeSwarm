package com.naeemsoft.beeswarm.lifecycle;

import com.naeemsoft.beeswarm.domain.*;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class BiologicalLifecycleEngineTest {
    @Test void immatureDroneCannotBecomeOperationalBeforeReadiness() {
        Drone drone = new Drone("D-1", LifecycleStage.EGG, 0, 0, 100, OperationalStatus.UNAVAILABLE,
                DroneRole.FORAGING, Set.of(DroneRole.FORAGING), 0, 1);
        var engine = new BiologicalLifecycleEngine(LifecycleRules.baseline());
        engine.advance(drone, 21);
        assertEquals(LifecycleStage.ADULT, drone.lifecycleStage());
        assertEquals(0.0, drone.maturity());
        engine.advance(drone, 1);
        assertEquals(1.0, drone.maturity());
    }
}

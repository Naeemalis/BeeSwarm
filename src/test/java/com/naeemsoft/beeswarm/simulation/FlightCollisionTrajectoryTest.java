package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.resources.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import static org.junit.jupiter.api.Assertions.*;

class FlightCollisionTrajectoryTest {
    private Drone drone(String id) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1.0, 90,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 4, 0.95);
    }

    @Test
    void detectsCrossingTrajectoriesEvenWhenEndpointsAreSeparated() {
        FlightSimulationEngine engine = new FlightSimulationEngine(SimulationConfig.defaults(),
                new TerrainMap(1.0), WeatherState.calm(), Season.SPRING, 10.0, 1.0);
        ResourceInventory inventory = new ResourceInventory();
        engine.launch(drone("DR-A"), new GeoPoint(0, 0, 0),
                new ResourcePatch("PATCH-A", ResourceType.NECTAR, new GeoPoint(4, 4, 0), 10), inventory);
        engine.launch(drone("DR-B"), new GeoPoint(0, 4, 0),
                new ResourcePatch("PATCH-B", ResourceType.NECTAR, new GeoPoint(4, 0, 0), 10), inventory);

        FlightStepResult result = engine.step(inventory);

        assertTrue(result.movedDroneIds().contains("DR-A"));
        assertTrue(result.heldDroneIds().contains("DR-B"));
        assertEquals(0.0, engine.missions().get(1).position()
                .distanceTo(new GeoPoint(0, 4, 0)), 1e-9);
    }
}

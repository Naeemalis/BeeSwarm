package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ResourceCollectionEngineTest {
    @Test
    void collectsAndDepositsOnlyAfterRoundTripAndChargesEnergy() {
        Drone drone = drone("DR-1", 90, DroneRole.FORAGING);
        ResourcePatch patch = new ResourcePatch("FLOWER-1", ResourceType.NECTAR, new GeoPoint(10, 0, 0), 8);
        ResourceInventory inventory = new ResourceInventory();
        var results = new ResourceCollectionEngine(SimulationConfig.defaults())
                .collect(new GeoPoint(0, 0, 0), List.of(drone), List.of(patch), inventory);
        assertTrue(results.get(0).successful());
        assertEquals(5, inventory.quantity(ResourceType.NECTAR));
        assertEquals(3, patch.quantity());
        assertEquals(87, drone.energy(), 1e-9);
    }

    @Test
    void refusesTripThatWouldBreakReturnReserveWithoutChangingStock() {
        Drone drone = drone("DR-2", 12, DroneRole.WATER_COLLECTION);
        ResourcePatch patch = new ResourcePatch("WATER-1", ResourceType.WATER, new GeoPoint(20, 0, 0), 10);
        ResourceInventory inventory = new ResourceInventory();
        var result = new ResourceCollectionEngine(SimulationConfig.defaults())
                .collect(new GeoPoint(0, 0, 0), List.of(drone), List.of(patch), inventory);
        assertFalse(result.get(0).successful());
        assertEquals(0, inventory.quantity(ResourceType.WATER));
        assertEquals(10, patch.quantity());
        assertEquals(12, drone.energy());
    }

    @Test
    void adverseWeatherCanPreventTripWithoutHarvestingSource() {
        Drone drone = drone("DR-WIND", 14.5, DroneRole.FORAGING);
        ResourcePatch patch = new ResourcePatch("FLOWER-WIND", ResourceType.NECTAR,
                new GeoPoint(10, 0, 0), 8);
        ResourceInventory inventory = new ResourceInventory();
        var engine = new ResourceCollectionEngine(SimulationConfig.defaults(),
                new com.naeemsoft.beeswarm.geography.TerrainMap(1.0),
                new WeatherState(-1.0, 0.0, 1.0, 2.0));

        var result = engine.collect(new GeoPoint(0, 0, 0), List.of(drone),
                List.of(patch), inventory);

        assertFalse(result.get(0).successful());
        assertEquals(8, patch.quantity());
        assertEquals(0, inventory.quantity(ResourceType.NECTAR));
        assertEquals(14.5, drone.energy(), 1e-9);
    }

    private Drone drone(String id, double energy, DroneRole role) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1, energy, OperationalStatus.AVAILABLE,
                role, EnumSet.of(role), 4, 0.95);
    }
}

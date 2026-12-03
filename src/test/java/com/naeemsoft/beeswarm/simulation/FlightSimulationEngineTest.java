package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.resources.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FlightSimulationEngineTest {
    private Drone drone(String id, double energy) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1.0, energy,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 4, 0.95);
    }

    private FlightSimulationEngine engine(double separation) {
        return new FlightSimulationEngine(SimulationConfig.defaults(),
                new TerrainMap(1.0), WeatherState.calm(), Season.SPRING, 2.0, separation);
    }

    @Test
    void movesByTicksAndDepositsOnlyAfterReturningToHive() {
        Drone drone = drone("DR-FLIGHT-1", 90);
        ResourcePatch patch = new ResourcePatch("FLOWER-FLIGHT-1", ResourceType.NECTAR,
                new GeoPoint(4, 0, 0), 10);
        ResourceInventory inventory = new ResourceInventory();
        FlightSimulationEngine engine = engine(0.25);
        FlightMission mission = engine.launch(drone, new GeoPoint(0, 0, 0), patch, inventory);

        engine.step(inventory);
        assertEquals(0, inventory.quantity(ResourceType.NECTAR));
        assertEquals(FlightStatus.OUTBOUND, mission.status());
        assertEquals(2.0, mission.position().x(), 1e-9);

        engine.step(inventory);
        assertEquals(0, inventory.quantity(ResourceType.NECTAR));
        assertEquals(FlightStatus.RETURNING, mission.status());
        assertEquals(5.0, mission.deliveredQuantity(), 1e-9);

        engine.step(inventory);
        assertEquals(0, inventory.quantity(ResourceType.NECTAR));
        engine.step(inventory);

        assertEquals(FlightStatus.COMPLETED, mission.status());
        assertEquals(5.0, inventory.quantity(ResourceType.NECTAR), 1e-9);
        assertEquals(0.0, mission.position().distanceTo(new GeoPoint(0, 0, 0)), 1e-9);
        assertEquals(4, engine.tick());
    }

    @Test
    void refusesMissionWithoutFullRoundTripEnergyReserve() {
        Drone drone = drone("DR-FLIGHT-2", 11.0);
        ResourcePatch patch = new ResourcePatch("FLOWER-FLIGHT-2", ResourceType.NECTAR,
                new GeoPoint(10, 0, 0), 10);
        FlightSimulationEngine engine = engine(0.25);

        assertThrows(IllegalStateException.class, () ->
                engine.launch(drone, new GeoPoint(0, 0, 0), patch, new ResourceInventory()));
        assertEquals(OperationalStatus.AVAILABLE, drone.status());
        assertEquals(10, patch.quantity());
    }

    @Test
    void collisionArbitrationHoldsConflictingDroneWithoutMovingIt() {
        Drone first = drone("DR-A", 90);
        Drone second = drone("DR-B", 90);
        FlightSimulationEngine engine = engine(1.5);
        ResourceInventory inventory = new ResourceInventory();
        engine.launch(first, new GeoPoint(0, 0, 0),
                new ResourcePatch("FLOWER-A", ResourceType.NECTAR, new GeoPoint(5, 0, 0), 10), inventory);
        engine.launch(second, new GeoPoint(0, 0, 0),
                new ResourcePatch("FLOWER-B", ResourceType.NECTAR, new GeoPoint(5, 1, 0), 10), inventory);

        FlightStepResult result = engine.step(inventory);

        assertTrue(result.movedDroneIds().contains("DR-A"));
        assertTrue(result.heldDroneIds().contains("DR-B"));
        assertEquals(0, engine.missions().get(1).position().distanceTo(new GeoPoint(0, 0, 0)), 1e-9);
    }

    @Test
    void lowEnergyDuringOutboundFlightTriggersReturnWithoutHarvesting() {
        Drone drone = drone("DR-EMERGENCY-RETURN", 90);
        ResourcePatch patch = new ResourcePatch("FLOWER-EMERGENCY", ResourceType.NECTAR,
                new GeoPoint(10, 0, 0), 10);
        ResourceInventory inventory = new ResourceInventory();
        FlightSimulationEngine engine = engine(0.25);
        FlightMission mission = engine.launch(drone, new GeoPoint(0, 0, 0), patch, inventory);

        engine.step(inventory);
        drone.consumeEnergy(79.2);
        engine.step(inventory);

        assertEquals(FlightStatus.RETURNING, mission.status());
        assertEquals(0, mission.deliveredQuantity(), 1e-9);
        assertEquals(10, patch.quantity(), 1e-9);

        for (int i = 0; i < 10 && mission.status() == FlightStatus.RETURNING; i++) {
            engine.step(inventory);
        }
        assertEquals(FlightStatus.COMPLETED, mission.status());
        assertEquals(0, inventory.quantity(ResourceType.NECTAR), 1e-9);
        assertEquals(0.0, mission.position().distanceTo(new GeoPoint(0, 0, 0)), 1e-9);
    }

    @Test
    void restingAvailableAdultDroneRestoresEnergyUpToMaximum() {
        Drone drone = drone("DR-REST", 96);
        drone.consumeEnergy(10);
        FlightSimulationEngine engine = engine(0.25);

        engine.restAvailableDrones(List.of(drone));

        assertEquals(94, drone.energy(), 1e-9);
        assertEquals(OperationalStatus.AVAILABLE, drone.status());
    }
}

package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.allocation.DynamicBiologicalRoleAllocator;
import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.groups.DynamicGroupManager;
import com.naeemsoft.beeswarm.resources.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ResourceMissionOrchestratorTest {
    private Drone forager(String id, double energy) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1.0, energy,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 5, 0.95);
    }

    private ResourceMissionOrchestrator orchestrator() {
        SwarmWorkCycle cycle = new SwarmWorkCycle(new ColonyWorkPlanner(5, 3),
                new DynamicBiologicalRoleAllocator(), new DynamicGroupManager());
        return new ResourceMissionOrchestrator(cycle);
    }

    private FlightSimulationEngine flightEngine() {
        return new FlightSimulationEngine(SimulationConfig.defaults(),
                new TerrainMap(1.0), WeatherState.calm(), Season.SPRING, 2.0, 0.25);
    }

    @Test
    void connectsAllocatedDroneToNearestCompatibleSourceAndDeliversAfterReturn() {
        Drone drone = forager("DR-ORCH-1", 90);
        GeoPoint hive = new GeoPoint(0, 0, 0);
        ResourceInventory inventory = new ResourceInventory();
        ResourcePatch far = new ResourcePatch("PATCH-FAR", ResourceType.NECTAR,
                new GeoPoint(8, 0, 0), 20);
        ResourcePatch near = new ResourcePatch("PATCH-NEAR", ResourceType.NECTAR,
                new GeoPoint(4, 0, 0), 20);
        ResourceMissionOrchestrator orchestrator = orchestrator();
        FlightSimulationEngine engine = flightEngine();

        OrchestratedWorkCycleResult result = orchestrator.execute(List.of(drone), inventory,
                new ColonyResourceTargets(5, 0, 0), Map.of(),
                List.of(far, near), hive, Season.SPRING, engine);

        assertEquals(1, result.launchedCount());
        assertEquals(0, result.rejectedCount());
        assertEquals("PATCH-NEAR", result.dispatches().get(0).sourceId());
        assertEquals(OperationalStatus.ASSIGNED, drone.status());
        assertEquals(0, inventory.quantity(ResourceType.NECTAR));

        for (int i = 0; i < 4; i++) engine.step(inventory);

        assertEquals(FlightStatus.COMPLETED, result.launchedMissions().get(0).status());
        assertEquals(5, inventory.quantity(ResourceType.NECTAR), 1e-9);
        assertEquals(OperationalStatus.AVAILABLE, drone.status());
    }

    @Test
    void releasesAllocationWhenNoCompatibleSeasonalSourceExists() {
        Drone drone = forager("DR-ORCH-2", 90);
        ResourcePatch pollen = new ResourcePatch("PATCH-POLLEN", ResourceType.POLLEN,
                new GeoPoint(2, 0, 0), 20);
        OrchestratedWorkCycleResult result = orchestrator().execute(List.of(drone),
                new ResourceInventory(), new ColonyResourceTargets(5, 0, 0), Map.of(),
                List.of(pollen), new GeoPoint(0, 0, 0), Season.SPRING, flightEngine());

        assertEquals(0, result.launchedCount());
        assertEquals(1, result.rejectedCount());
        assertFalse(result.dispatches().get(0).launched());
        assertEquals(OperationalStatus.AVAILABLE, drone.status());
    }

    @Test
    void triesNextSourceWhenNearestSourceCannotMeetFlightEnergyReserve() {
        Drone drone = forager("DR-ORCH-3", 25);
        GeoPoint hive = new GeoPoint(0, 0, 0);
        ResourcePatch unreachable = new ResourcePatch("PATCH-TOO-FAR", ResourceType.NECTAR,
                new GeoPoint(100, 0, 0), 20);
        ResourcePatch reachable = new ResourcePatch("PATCH-REACHABLE", ResourceType.NECTAR,
                new GeoPoint(4, 0, 0), 20);
        OrchestratedWorkCycleResult result = orchestrator().execute(List.of(drone),
                new ResourceInventory(), new ColonyResourceTargets(5, 0, 0), Map.of(),
                List.of(unreachable, reachable), hive, Season.SPRING, flightEngine());

        assertEquals(1, result.launchedCount());
        assertEquals("PATCH-REACHABLE", result.dispatches().get(0).sourceId());
    }
}

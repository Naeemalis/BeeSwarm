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

class MissionOutcomeMonitorTest {
    private Drone forager(String id) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1.0, 90,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 5, 0.95);
    }

    private ResourceMissionOrchestrator orchestrator() {
        SwarmWorkCycle cycle = new SwarmWorkCycle(new ColonyWorkPlanner(5, 3),
                new DynamicBiologicalRoleAllocator(), new DynamicGroupManager());
        return new ResourceMissionOrchestrator(cycle);
    }

    private FlightSimulationEngine engine() {
        return new FlightSimulationEngine(SimulationConfig.defaults(),
                new TerrainMap(1.0), WeatherState.calm(), Season.SPRING, 2.0, 0.25);
    }

    private OrchestratedWorkCycleResult launch(Drone drone, ResourceInventory inventory,
                                                FlightSimulationEngine engine,
                                                List<ResourcePatch> patches) {
        return orchestrator().execute(List.of(drone), inventory,
                new ColonyResourceTargets(5, 0, 0), Map.of(), patches,
                new GeoPoint(0, 0, 0), Season.SPRING, engine);
    }

    @Test
    void tracksFlightPhasesAndCountsDeliveredResourcesByGroupOnlyAfterReturn() {
        Drone drone = forager("DR-MONITOR-1");
        ResourceInventory inventory = new ResourceInventory();
        FlightSimulationEngine engine = engine();
        OrchestratedWorkCycleResult cycle = launch(drone, inventory, engine, List.of(
                new ResourcePatch("PATCH-MONITOR-1", ResourceType.NECTAR,
                        new GeoPoint(4, 0, 0), 20)));
        MissionOutcomeMonitor monitor = new MissionOutcomeMonitor();
        monitor.register(cycle, engine.tick());

        assertEquals(MissionOutcomeStatus.OUTBOUND, monitor.report(0).outcomes().get(0).status());
        assertEquals(0, monitor.report(0).deliveredQuantity());

        engine.step(inventory);
        MissionOutcomeReport outbound = monitor.observe(engine);
        assertEquals(MissionOutcomeStatus.OUTBOUND, outbound.outcomes().get(0).status());
        assertEquals(0, outbound.deliveredQuantity());

        for (int i = 0; i < 3; i++) engine.step(inventory);
        MissionOutcomeReport completed = monitor.observe(engine);
        String groupId = "cycle-0001/" + cycle.workCycle().groups().get(0).id();

        assertEquals(1, completed.completedMissions());
        assertEquals(0, completed.abortedMissions());
        assertEquals(5, completed.deliveredQuantity(), 1e-9);
        assertEquals(5, inventory.quantity(ResourceType.NECTAR), 1e-9);
        assertEquals(MissionOutcomeStatus.COMPLETED, completed.outcomes().get(0).status());
        assertEquals(1, completed.groupMetrics().get(groupId).completedMissions());
        assertEquals(5, completed.groupMetrics().get(groupId).deliveredByResource()
                .get(ResourceType.NECTAR), 1e-9);
        assertEquals(1.0, completed.groupMetrics().get(groupId).successRate(), 1e-9);
    }

    @Test
    void recordsRejectedDispatchAndAttributesItToItsTaskGroup() {
        Drone drone = forager("DR-MONITOR-2");
        FlightSimulationEngine engine = engine();
        OrchestratedWorkCycleResult cycle = launch(drone, new ResourceInventory(), engine, List.of(
                new ResourcePatch("PATCH-WRONG-TYPE", ResourceType.POLLEN,
                        new GeoPoint(2, 0, 0), 20)));
        MissionOutcomeMonitor monitor = new MissionOutcomeMonitor();
        monitor.register(cycle, engine.tick());

        MissionOutcomeReport report = monitor.report(0);
        String groupId = "cycle-0001/" + cycle.workCycle().groups().get(0).id();
        assertEquals(1, report.rejectedDispatches());
        assertEquals(MissionOutcomeStatus.DISPATCH_REJECTED, report.outcomes().get(0).status());
        assertEquals(1, report.groupMetrics().get(groupId).rejectedDispatches());
        assertEquals(0, report.groupMetrics().get(groupId).missionCount());
    }

    @Test
    void abortedFlightIsNotCountedAsDeliveredProductivity() {
        Drone drone = forager("DR-MONITOR-3");
        ResourceInventory inventory = new ResourceInventory();
        FlightSimulationEngine engine = engine();
        OrchestratedWorkCycleResult cycle = launch(drone, inventory, engine, List.of(
                new ResourcePatch("PATCH-MONITOR-3", ResourceType.NECTAR,
                        new GeoPoint(4, 0, 0), 20)));
        MissionOutcomeMonitor monitor = new MissionOutcomeMonitor();
        monitor.register(cycle, engine.tick());
        drone.consumeEnergy(89.9);

        engine.step(inventory);
        MissionOutcomeReport report = monitor.observe(engine);
        String groupId = "cycle-0001/" + cycle.workCycle().groups().get(0).id();

        assertEquals(1, report.abortedMissions());
        assertEquals(0, report.completedMissions());
        assertEquals(0, report.deliveredQuantity(), 1e-9);
        assertEquals(0, inventory.quantity(ResourceType.NECTAR), 1e-9);
        assertEquals(1, report.groupMetrics().get(groupId).abortedMissions());
        assertEquals(0, report.groupMetrics().get(groupId).deliveredQuantity(), 1e-9);
    }

    @Test
    void namespacesRepeatedPlannerTaskIdsAcrossSeparateWorkCycles() {
        ResourceInventory inventory = new ResourceInventory();
        FlightSimulationEngine engine = engine();
        ResourcePatch patchA = new ResourcePatch("PATCH-CYCLE-A", ResourceType.NECTAR,
                new GeoPoint(4, 0, 0), 20);
        ResourcePatch patchB = new ResourcePatch("PATCH-CYCLE-B", ResourceType.NECTAR,
                new GeoPoint(5, 0, 0), 20);
        OrchestratedWorkCycleResult first = launch(forager("DR-CYCLE-A"), inventory,
                engine, List.of(patchA));
        OrchestratedWorkCycleResult second = launch(forager("DR-CYCLE-B"), inventory,
                engine, List.of(patchB));
        MissionOutcomeMonitor monitor = new MissionOutcomeMonitor();

        monitor.register(first, engine.tick());
        monitor.register(second, engine.tick());
        MissionOutcomeReport report = monitor.report(engine.tick());

        assertEquals(2, report.outcomes().size());
        assertEquals(2, report.groupMetrics().size());
        assertTrue(report.outcomes().stream().anyMatch(o -> o.taskId().startsWith("cycle-0001/")));
        assertTrue(report.outcomes().stream().anyMatch(o -> o.taskId().startsWith("cycle-0002/")));
    }

}

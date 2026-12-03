package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.allocation.DynamicBiologicalRoleAllocator;
import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.groups.DynamicGroupManager;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import com.naeemsoft.beeswarm.resources.ResourceType;
import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SwarmWorkCycleTest {
    private Drone drone(String id, DroneRole primary, DroneRole... roles) {
        return new Drone(id, LifecycleStage.ADULT, 24, 1.0, 90,
                OperationalStatus.AVAILABLE, primary, EnumSet.copyOf(List.of(roles)), 6, 0.95);
    }

    @Test
    void plansOnlyResourceDeficitsAndBuildsRoleGroups() {
        ResourceInventory inventory = new ResourceInventory();
        inventory.deposit(ResourceType.POLLEN, 5);
        ColonyResourceTargets targets = new ColonyResourceTargets(10, 5, 5);
        List<Drone> drones = List.of(
                drone("DR-NECTAR", DroneRole.FORAGING, DroneRole.FORAGING),
                drone("DR-WATER", DroneRole.WATER_COLLECTION, DroneRole.WATER_COLLECTION));

        SwarmWorkCycle cycle = new SwarmWorkCycle(new ColonyWorkPlanner(5, 4),
                new DynamicBiologicalRoleAllocator(), new DynamicGroupManager());
        SwarmWorkCycleResult result = cycle.execute(drones, inventory, targets, Map.of());

        assertEquals(3, result.plannedDemands().size());
        assertEquals(2, result.assignments().size());
        assertEquals(2, result.groups().size());
        assertEquals(2, result.metrics().assignedDrones());
        assertEquals(3, result.metrics().plannedTasks());
        assertEquals(2.0 / 3.0, result.metrics().taskFulfillment(), 1e-9);
        assertEquals(1.0, result.metrics().primaryRoleRatio(), 1e-9);
        assertEquals(2, result.metrics().assignmentsByRole().size());
        assertTrue(result.groups().stream().allMatch(g -> g.memberDroneIds().contains(g.leaderDroneId())));
    }

    @Test
    void unsafeResourceAreaProducesNoDispatchableTask() {
        ResourceInventory inventory = new ResourceInventory();
        ColonyResourceTargets targets = new ColonyResourceTargets(10, 0, 0);
        Map<ResourceType, Double> safety = new EnumMap<>(ResourceType.class);
        safety.put(ResourceType.NECTAR, 0.2);
        Drone forager = drone("DR-1", DroneRole.FORAGING, DroneRole.FORAGING);

        SwarmWorkCycle cycle = new SwarmWorkCycle(new ColonyWorkPlanner(5, 3),
                new DynamicBiologicalRoleAllocator(), new DynamicGroupManager());
        SwarmWorkCycleResult result = cycle.execute(List.of(forager), inventory, targets, safety);

        assertEquals(2, result.plannedDemands().size());
        assertTrue(result.assignments().isEmpty());
        assertTrue(result.groups().isEmpty());
        assertEquals(0.0, result.metrics().taskFulfillment(), 1e-9);
    }

    @Test
    void waxIsNeverPlannedAsAnEnvironmentalCollectionTask() {
        ResourceInventory inventory = new ResourceInventory();
        inventory.deposit(ResourceType.WAX, 0);
        ColonyResourceTargets targets = new ColonyResourceTargets(0, 0, 0);
        var demands = new ColonyWorkPlanner(5, 2).plan(inventory, targets, Map.of());
        assertTrue(demands.isEmpty());
    }

    @Test
    void plannerCapsTripCountAndRejectsInvalidSafety() {
        ResourceInventory inventory = new ResourceInventory();
        ColonyResourceTargets targets = new ColonyResourceTargets(100, 0, 0);
        var planner = new ColonyWorkPlanner(5, 3);
        assertEquals(3, planner.plan(inventory, targets, Map.of()).size());
        assertThrows(IllegalArgumentException.class,
                () -> planner.plan(inventory, targets, Map.of(ResourceType.NECTAR, 1.5)));
    }
}

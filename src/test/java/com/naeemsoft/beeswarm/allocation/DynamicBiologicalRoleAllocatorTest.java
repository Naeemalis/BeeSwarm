package com.naeemsoft.beeswarm.allocation;

import com.naeemsoft.beeswarm.domain.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DynamicBiologicalRoleAllocatorTest {
    private Drone drone(String id, DroneRole primary, Set<DroneRole> roles, LifecycleStage stage) {
        return new Drone(id, stage, 30, stage == LifecycleStage.ADULT ? 1 : 0, 90,
                stage == LifecycleStage.ADULT ? OperationalStatus.AVAILABLE : OperationalStatus.UNAVAILABLE,
                primary, roles, 5, .9);
    }

    @Test void selectsQualifiedAlternativeRoleAndRejectsImmatureDrone() {
        Drone alternative = drone("D-2", DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING, DroneRole.WATER_COLLECTION), LifecycleStage.ADULT);
        Drone immature = drone("D-1", DroneRole.WATER_COLLECTION,
                Set.of(DroneRole.WATER_COLLECTION), LifecycleStage.PUPA);
        var task = new TaskDemand("T-1", DroneRole.WATER_COLLECTION, .9, .9);
        var assignments = new DynamicBiologicalRoleAllocator().allocate(List.of(immature, alternative), List.of(task));
        assertEquals(1, assignments.size());
        assertEquals("D-2", assignments.get(0).droneId());
        assertFalse(assignments.get(0).primaryRole());
    }

    @Test void aDroneCannotReceiveTwoTasksInOneAllocationPass() {
        Drone only = drone("D-1", DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING, DroneRole.WATER_COLLECTION), LifecycleStage.ADULT);
        var tasks = List.of(new TaskDemand("T-1", DroneRole.FORAGING, .8, .9),
                new TaskDemand("T-2", DroneRole.WATER_COLLECTION, .9, .9));
        var assignments = new DynamicBiologicalRoleAllocator().allocate(List.of(only), tasks);
        assertEquals(1, assignments.size());
    }
}

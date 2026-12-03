package com.naeemsoft.beeswarm;

import com.naeemsoft.beeswarm.allocation.DynamicBiologicalRoleAllocator;
import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.domain.LifecycleStage;
import com.naeemsoft.beeswarm.domain.OperationalStatus;
import com.naeemsoft.beeswarm.domain.TaskDemand;

import java.util.EnumSet;
import java.util.List;

/** Command-line entry point for the first deterministic BeeSwarm scenario. */
public final class BeeSwarmApplication {
    private BeeSwarmApplication() { }

    public static void main(String[] args) {
        Drone scout = new Drone("DR-001", LifecycleStage.ADULT, 25, 1.0, 92,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING, DroneRole.WATER_COLLECTION), 8, 0.95);
        Drone waterCollector = new Drone("DR-002", LifecycleStage.ADULT, 30, 1.0, 78,
                OperationalStatus.AVAILABLE, DroneRole.WATER_COLLECTION,
                EnumSet.of(DroneRole.WATER_COLLECTION, DroneRole.FORAGING), 5, 0.90);
        Drone immature = new Drone("DR-003", LifecycleStage.PUPA, 18, 0.0, 100,
                OperationalStatus.UNAVAILABLE, DroneRole.HIVE_MAINTENANCE,
                EnumSet.of(DroneRole.HIVE_MAINTENANCE), 0, 1.0);

        TaskDemand demand = new TaskDemand("TASK-WATER-01", DroneRole.WATER_COLLECTION, 0.9, 0.8);
        var result = new DynamicBiologicalRoleAllocator().allocate(List.of(scout, waterCollector, immature), List.of(demand));
        result.forEach(assignment -> System.out.printf("%s -> %s (score %.2f)%n",
                assignment.droneId(), assignment.taskId(), assignment.score()));
        System.out.printf("Assignments created: %d%n", result.size());
    }
}

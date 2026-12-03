package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.domain.TaskDemand;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Converts stock deficits into central work demand. One task represents one planned
 * collection trip; wax is excluded because it is produced inside the hive.
 */
public final class ColonyWorkPlanner {
    private final double collectionPerTrip;
    private final int maximumTasksPerResource;

    public ColonyWorkPlanner(double collectionPerTrip, int maximumTasksPerResource) {
        if (!Double.isFinite(collectionPerTrip) || collectionPerTrip <= 0
                || maximumTasksPerResource < 1) {
            throw new IllegalArgumentException("Invalid work-planning configuration");
        }
        this.collectionPerTrip = collectionPerTrip;
        this.maximumTasksPerResource = maximumTasksPerResource;
    }

    public List<TaskDemand> plan(ResourceInventory inventory, ColonyResourceTargets targets,
                                 Map<ResourceType, Double> safetyLevels) {
        Objects.requireNonNull(inventory);
        Objects.requireNonNull(targets);
        Objects.requireNonNull(safetyLevels);
        List<TaskDemand> demands = new ArrayList<>();
        for (ResourceType type : List.of(ResourceType.NECTAR, ResourceType.POLLEN, ResourceType.WATER)) {
            double target = targets.targetFor(type);
            double deficit = Math.max(0, target - inventory.quantity(type));
            if (deficit <= 1e-9 || target == 0) continue;
            double safety = safetyLevels.getOrDefault(type, 1.0);
            if (!Double.isFinite(safety) || safety < 0 || safety > 1) {
                throw new IllegalArgumentException("Safety level must be in [0,1] for " + type);
            }
            int trips = Math.min(maximumTasksPerResource,
                    (int) Math.ceil(deficit / collectionPerTrip));
            double urgency = Math.min(1.0, deficit / target);
            DroneRole role = roleFor(type);
            for (int i = 1; i <= trips; i++) {
                demands.add(new TaskDemand(type.name() + "-TRIP-" + String.format("%03d", i),
                        role, urgency, safety));
            }
        }
        return demands.stream().sorted(Comparator.comparingDouble(TaskDemand::demandLevel).reversed()
                .thenComparing(TaskDemand::taskId)).toList();
    }

    private static DroneRole roleFor(ResourceType type) {
        return switch (type) {
            case NECTAR -> DroneRole.FORAGING;
            case POLLEN -> DroneRole.POLLEN_COLLECTION;
            case WATER -> DroneRole.WATER_COLLECTION;
            case WAX -> throw new IllegalArgumentException("Wax is produced in the hive");
        };
    }
}

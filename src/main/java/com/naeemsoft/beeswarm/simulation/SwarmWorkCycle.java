package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.allocation.DynamicBiologicalRoleAllocator;
import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.TaskDemand;
import com.naeemsoft.beeswarm.groups.DynamicGroupManager;
import com.naeemsoft.beeswarm.groups.SwarmGroup;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One central colony work cycle: calculate stock deficits, create trip demands,
 * allocate eligible drones, form hierarchical groups, and calculate performance.
 */
public final class SwarmWorkCycle {
    private final ColonyWorkPlanner planner;
    private final DynamicBiologicalRoleAllocator allocator;
    private final DynamicGroupManager groupManager;

    public SwarmWorkCycle(ColonyWorkPlanner planner, DynamicBiologicalRoleAllocator allocator,
                          DynamicGroupManager groupManager) {
        this.planner = Objects.requireNonNull(planner);
        this.allocator = Objects.requireNonNull(allocator);
        this.groupManager = Objects.requireNonNull(groupManager);
    }

    public SwarmWorkCycleResult execute(List<Drone> drones, ResourceInventory inventory,
                                        ColonyResourceTargets targets,
                                        Map<ResourceType, Double> safetyLevels) {
        Objects.requireNonNull(drones);
        int eligible = (int) drones.stream().filter(Drone::isOperationalAdult).count();
        List<TaskDemand> demands = planner.plan(inventory, targets, safetyLevels);
        var assignments = allocator.allocate(drones, demands);
        List<SwarmGroup> groups = groupManager.formGroups(drones, assignments);
        SwarmPerformanceMetrics metrics = SwarmPerformanceMetrics.calculate(
                drones, assignments, groups, demands.size(), eligible);
        return new SwarmWorkCycleResult(demands, assignments, groups, metrics);
    }
}

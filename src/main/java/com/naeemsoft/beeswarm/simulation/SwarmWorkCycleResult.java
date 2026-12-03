package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.TaskAssignment;
import com.naeemsoft.beeswarm.domain.TaskDemand;
import com.naeemsoft.beeswarm.groups.SwarmGroup;
import java.util.List;
import java.util.Objects;

/** Auditable output of one demand-plan, allocation, and group-formation cycle. */
public record SwarmWorkCycleResult(List<TaskDemand> plannedDemands,
                                   List<TaskAssignment> assignments,
                                   List<SwarmGroup> groups,
                                   SwarmPerformanceMetrics metrics) {
    public SwarmWorkCycleResult {
        plannedDemands = List.copyOf(plannedDemands);
        assignments = List.copyOf(assignments);
        groups = List.copyOf(groups);
        Objects.requireNonNull(metrics);
    }
}

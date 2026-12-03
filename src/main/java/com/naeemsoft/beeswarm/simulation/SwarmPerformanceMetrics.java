package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.domain.TaskAssignment;
import com.naeemsoft.beeswarm.groups.SwarmGroup;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Immutable operational metrics for one central allocation cycle. */
public record SwarmPerformanceMetrics(int plannedTasks, int eligibleDrones, int assignedDrones,
                                      int groupCount, double taskFulfillment,
                                      double primaryRoleRatio, double averageAssignedEnergy,
                                      double averageAllocationScore,
                                      Map<DroneRole, Integer> assignmentsByRole) {
    public SwarmPerformanceMetrics {
        assignmentsByRole = Map.copyOf(assignmentsByRole);
    }

    public static SwarmPerformanceMetrics calculate(List<Drone> drones, List<TaskAssignment> assignments,
                                                     List<SwarmGroup> groups, int plannedTasks,
                                                     int eligibleDrones) {
        Map<String, Drone> byId = drones.stream().collect(java.util.stream.Collectors.toMap(
                Drone::id, drone -> drone, (first, ignored) -> first));
        EnumMap<DroneRole, Integer> byRole = new EnumMap<>(DroneRole.class);
        int primary = 0;
        double energy = 0;
        double score = 0;
        for (TaskAssignment assignment : assignments) {
            byRole.merge(assignment.assignedRole(), 1, Integer::sum);
            if (assignment.primaryRole()) primary++;
            Drone drone = byId.get(assignment.droneId());
            if (drone != null) energy += drone.energy();
            score += assignment.score();
        }
        int count = assignments.size();
        return new SwarmPerformanceMetrics(plannedTasks, eligibleDrones, count, groups.size(),
                plannedTasks == 0 ? 1.0 : (double) count / plannedTasks,
                count == 0 ? 1.0 : (double) primary / count,
                count == 0 ? 0.0 : energy / count,
                count == 0 ? 0.0 : score / count, byRole);
    }
}

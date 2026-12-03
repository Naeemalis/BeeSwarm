package com.naeemsoft.beeswarm.groups;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.domain.TaskAssignment;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Builds groups from the current central allocation; leadership is selected deterministically. */
public final class DynamicGroupManager {
    public List<SwarmGroup> formGroups(List<Drone> drones, List<TaskAssignment> assignments) {
        Objects.requireNonNull(drones);
        Objects.requireNonNull(assignments);
        Map<String, Drone> byId = new LinkedHashMap<>();
        drones.forEach(drone -> byId.put(drone.id(), drone));
        Map<DroneRole, List<Drone>> membersByRole = new LinkedHashMap<>();
        for (TaskAssignment assignment : assignments) {
            Drone drone = byId.get(assignment.droneId());
            if (drone != null) membersByRole.computeIfAbsent(assignment.assignedRole(), ignored -> new ArrayList<>()).add(drone);
        }
        List<SwarmGroup> groups = new ArrayList<>();
        membersByRole.forEach((role, members) -> {
            members.sort(Comparator.comparingDouble(DynamicGroupManager::leadershipScore).reversed()
                    .thenComparing(Drone::id));
            String leader = members.get(0).id();
            List<String> ids = members.stream().map(Drone::id).sorted().toList();
            groups.add(new SwarmGroup("GROUP-" + role.name(), role, leader, ids));
        });
        return List.copyOf(groups);
    }

    private static double leadershipScore(Drone drone) {
        return drone.safetyReadiness() * 40 + drone.energy() * 0.3 + drone.experience() * 2;
    }
}

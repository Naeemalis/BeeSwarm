package com.naeemsoft.beeswarm.groups;

import com.naeemsoft.beeswarm.domain.DroneRole;
import java.util.List;
import java.util.Objects;

/** Dynamic task-oriented group with one hierarchical leader and immutable membership. */
public record SwarmGroup(String id, DroneRole role, String leaderDroneId, List<String> memberDroneIds) {
    public SwarmGroup {
        Objects.requireNonNull(id);
        Objects.requireNonNull(role);
        Objects.requireNonNull(leaderDroneId);
        memberDroneIds = List.copyOf(memberDroneIds);
        if (id.isBlank() || leaderDroneId.isBlank() || memberDroneIds.isEmpty()
                || !memberDroneIds.contains(leaderDroneId)) {
            throw new IllegalArgumentException("Group leader must be a member of a non-empty group");
        }
    }
}

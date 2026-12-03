package com.naeemsoft.beeswarm.groups;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.domain.LifecycleStage;
import com.naeemsoft.beeswarm.domain.OperationalStatus;
import com.naeemsoft.beeswarm.domain.TaskAssignment;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DynamicGroupManagerTest {
    @Test
    void formsRoleGroupAndSelectsSafestExperiencedLeader() {
        Drone a = drone("DR-1", 60, 2);
        Drone b = drone("DR-2", 90, 8);
        List<TaskAssignment> tasks = List.of(
                new TaskAssignment("T-1", "DR-1", DroneRole.FORAGING, 80, true, "primary"),
                new TaskAssignment("T-2", "DR-2", DroneRole.FORAGING, 75, true, "primary"));
        List<SwarmGroup> groups = new DynamicGroupManager().formGroups(List.of(a, b), tasks);
        assertEquals(1, groups.size());
        assertEquals("DR-2", groups.get(0).leaderDroneId());
        assertEquals(2, groups.get(0).memberDroneIds().size());
    }

    private Drone drone(String id, double energy, int experience) {
        return new Drone(id, LifecycleStage.ADULT, 20, 1, energy, OperationalStatus.AVAILABLE,
                DroneRole.FORAGING, EnumSet.of(DroneRole.FORAGING), experience, 0.95);
    }
}

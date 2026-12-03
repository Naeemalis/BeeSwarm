package com.naeemsoft.beeswarm.allocation;

import com.naeemsoft.beeswarm.domain.*;
import java.util.*;

/** Central hybrid-role allocator with hard eligibility gates and deterministic tie-breaking. */
public final class DynamicBiologicalRoleAllocator {
    private final AllocationWeights weights;
    public DynamicBiologicalRoleAllocator() { this(AllocationWeights.baseline()); }
    public DynamicBiologicalRoleAllocator(AllocationWeights weights) { this.weights = Objects.requireNonNull(weights); }

    public List<TaskAssignment> allocate(List<Drone> drones, List<TaskDemand> demands) {
        Set<String> usedDrones = new HashSet<>();
        Set<String> usedTasks = new HashSet<>();
        List<TaskAssignment> assignments = new ArrayList<>();
        for (TaskDemand task : demands.stream().sorted(Comparator.comparingDouble(TaskDemand::demandLevel).reversed()
                .thenComparing(TaskDemand::taskId)).toList()) {
            if (!usedTasks.add(task.taskId())) continue;
            drones.stream()
                    .filter(d -> !usedDrones.contains(d.id()))
                    .filter(Drone::isOperationalAdult)
                    .filter(d -> d.canPerform(task.requiredRole()))
                    .filter(d -> d.energy() >= 20 && d.safetyReadiness() >= 0.5)
                    .filter(d -> task.safetyLevel() >= 0.5)
                    .map(d -> new Candidate(d, score(d, task)))
                    .filter(c -> c.score() > 0)
                    .sorted(Comparator.comparingDouble(Candidate::score).reversed()
                            .thenComparing(c -> c.drone().id()))
                    .findFirst()
                    .ifPresent(candidate -> {
                        Drone drone = candidate.drone();
                        drone.assign(task.requiredRole());
                        usedDrones.add(drone.id());
                        assignments.add(new TaskAssignment(task.taskId(), drone.id(), task.requiredRole(),
                                candidate.score(), drone.primaryRole() == task.requiredRole(),
                                drone.primaryRole() == task.requiredRole() ? "Primary role match" : "Qualified alternative role"));
                    });
        }
        return List.copyOf(assignments);
    }

    private double score(Drone d, TaskDemand t) {
        double demand = t.demandLevel();
        double capability = d.canPerform(t.requiredRole()) ? 1 : 0;
        double maturity = d.maturity();
        double energy = d.energy() / 100.0;
        double experience = Math.min(d.experience() / 10.0, 1.0);
        double safety = d.safetyReadiness() * t.safetyLevel();
        double score = 100 * (weights.demand() * demand + weights.capability() * capability
                + weights.maturity() * maturity + weights.energy() * energy
                + weights.experience() * experience + weights.safety() * safety);
        if (d.primaryRole() == t.requiredRole()) score += 5.0; // stability preference
        return Math.min(score, 100.0);
    }
    private record Candidate(Drone drone, double score) { }
}

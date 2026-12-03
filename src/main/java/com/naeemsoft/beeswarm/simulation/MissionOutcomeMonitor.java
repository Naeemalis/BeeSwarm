package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.groups.SwarmGroup;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reconciles task dispatches with the authoritative flight mission state.
 * A resource counts as delivered only when the flight engine reports COMPLETED.
 */
public final class MissionOutcomeMonitor {
    private long cycleSequence;
    private final Map<FlightMission, String> taskIdsByMission = new IdentityHashMap<>();
    private final Map<FlightMission, String> groupIdsByMission = new IdentityHashMap<>();
    private final Map<String, MissionOutcome> outcomesByTask = new LinkedHashMap<>();

    public synchronized void register(OrchestratedWorkCycleResult result, long currentTick) {
        Objects.requireNonNull(result);
        if (currentTick < 0) throw new IllegalArgumentException("Tick cannot be negative");
        String cycleId = "cycle-" + String.format("%04d", ++cycleSequence);
        Map<String, String> groupByDrone = new LinkedHashMap<>();
        for (SwarmGroup group : result.workCycle().groups()) {
            for (String droneId : group.memberDroneIds()) {
                groupByDrone.put(droneId, cycleId + "/" + group.id());
            }
        }

        int missionIndex = 0;
        for (MissionDispatch dispatch : result.dispatches()) {
            if (!dispatch.launched()) {
                putNew(new MissionOutcome(cycleId + "/" + dispatch.taskId(), dispatch.droneId(),
                        groupByDrone.get(dispatch.droneId()), null, dispatch.resourceType(),
                        MissionOutcomeStatus.DISPATCH_REJECTED, dispatch.detail(),
                        currentTick, currentTick, 0, 0, 0, 0));
                continue;
            }
            FlightMission mission = result.launchedMissions().get(missionIndex++);
            if (!mission.drone().id().equals(dispatch.droneId())
                    || !mission.source().id().equals(dispatch.sourceId())) {
                throw new IllegalArgumentException("Dispatch and launched mission ordering do not match");
            }
            String trackedTaskId = cycleId + "/" + dispatch.taskId();
            taskIdsByMission.put(mission, trackedTaskId);
            groupIdsByMission.put(mission, groupByDrone.get(dispatch.droneId()));
            putNew(snapshot(mission, trackedTaskId, groupByDrone.get(dispatch.droneId()),
                    currentTick, currentTick));
        }
    }

    /** Call after each engine tick to reconcile all registered missions. */
    public synchronized MissionOutcomeReport observe(FlightSimulationEngine engine) {
        Objects.requireNonNull(engine);
        long tick = engine.tick();
        for (FlightMission mission : engine.missions()) {
            String taskId = taskIdsByMission.get(mission);
            if (taskId == null) continue;
            String groupId = groupIdsByMission.get(mission);
            MissionOutcome previous = outcomesByTask.get(taskId);
            MissionOutcome next = snapshot(mission, taskId, groupId,
                    previous.launchedAtTick(), tick);
            outcomesByTask.put(taskId, next);
        }
        return report(tick);
    }

    public synchronized MissionOutcomeReport report(long observedTick) {
        if (observedTick < 0) throw new IllegalArgumentException("Tick cannot be negative");
        List<MissionOutcome> outcomes = outcomesByTask.values().stream()
                .sorted(Comparator.comparing(MissionOutcome::taskId)).toList();
        Map<String, MutableGroupMetrics> mutableGroups = new LinkedHashMap<>();
        int completed = 0, aborted = 0, rejected = 0;
        double delivered = 0, energy = 0;
        for (MissionOutcome outcome : outcomes) {
            if (outcome.status() == MissionOutcomeStatus.DISPATCH_REJECTED) rejected++;
            else {
                MutableGroupMetrics group = outcome.groupId() == null ? null
                        : mutableGroups.computeIfAbsent(outcome.groupId(), ignored -> new MutableGroupMetrics());
                if (group != null) group.missionCount++;
                if (outcome.status() == MissionOutcomeStatus.COMPLETED) {
                    completed++;
                    delivered += outcome.deliveredQuantity();
                    if (group != null) {
                        group.completed++;
                        group.delivered += outcome.deliveredQuantity();
                        group.byResource.merge(outcome.resourceType(), outcome.deliveredQuantity(), Double::sum);
                    }
                } else if (outcome.status() == MissionOutcomeStatus.ABORTED) {
                    aborted++;
                    if (group != null) group.aborted++;
                }
                if (group != null) group.energy += outcome.energySpent();
                energy += outcome.energySpent();
            }
        }
        Map<String, GroupProductivityMetrics> groupMetrics = new LinkedHashMap<>();
        mutableGroups.forEach((id, group) -> {
            double rate = group.missionCount == 0 ? 0
                    : (double) group.completed / group.missionCount;
            groupMetrics.put(id, new GroupProductivityMetrics(id, group.missionCount,
                    group.completed, group.aborted, 0, rate, group.delivered,
                    group.energy, group.byResource));
        });
        // Rejected dispatches are attributed to their group even though no flight was launched.
        for (MissionOutcome outcome : outcomes) {
            if (outcome.status() == MissionOutcomeStatus.DISPATCH_REJECTED && outcome.groupId() != null) {
                MutableGroupMetrics group = mutableGroups.computeIfAbsent(
                        outcome.groupId(), ignored -> new MutableGroupMetrics());
                group.rejected++;
            }
        }
        mutableGroups.forEach((id, group) -> {
            double rate = group.missionCount == 0 ? 0 : (double) group.completed / group.missionCount;
            groupMetrics.put(id, new GroupProductivityMetrics(id, group.missionCount,
                    group.completed, group.aborted, group.rejected, rate, group.delivered,
                    group.energy, group.byResource));
        });
        return new MissionOutcomeReport(observedTick, outcomes, groupMetrics, completed,
                aborted, rejected, delivered, energy);
    }

    private void putNew(MissionOutcome outcome) {
        if (outcomesByTask.putIfAbsent(outcome.taskId(), outcome) != null) {
            throw new IllegalArgumentException("Duplicate task outcome: " + outcome.taskId());
        }
    }

    private static MissionOutcome snapshot(FlightMission mission, String taskId, String groupId,
                                           long launchedAtTick, long observedAtTick) {
        MissionOutcomeStatus status = switch (mission.status()) {
            case OUTBOUND -> MissionOutcomeStatus.OUTBOUND;
            case RETURNING -> MissionOutcomeStatus.RETURNING;
            case COMPLETED -> MissionOutcomeStatus.COMPLETED;
            case ABORTED -> MissionOutcomeStatus.ABORTED;
            case RESTING -> throw new IllegalStateException("Flight mission cannot be resting");
        };
        double delivered = status == MissionOutcomeStatus.COMPLETED
                ? mission.deliveredQuantity() : 0;
        return new MissionOutcome(taskId, mission.drone().id(), groupId,
                mission.source().id(), mission.resourceType(), status, mission.message(),
                launchedAtTick, observedAtTick, mission.deliveredQuantity(), delivered,
                mission.distanceTravelled(), mission.energySpent());
    }

    private static final class MutableGroupMetrics {
        int missionCount;
        int completed;
        int aborted;
        int rejected;
        double delivered;
        double energy;
        final EnumMap<ResourceType, Double> byResource = new EnumMap<>(ResourceType.class);
    }
}

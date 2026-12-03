package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Retries aborted collection missions using a different eligible drone and an
 * unused, seasonally available source. The flight engine remains authoritative
 * for route safety, energy, collection, and delivery.
 *
 * A retry is launched only after the previous attempt is terminal. The original
 * failed drone and every replacement already used for the task are excluded.
 */
public final class DynamicRecoveryEngine {
    private final int maximumRetries;
    private final Map<String, TaskRecovery> recoveries = new LinkedHashMap<>();

    public DynamicRecoveryEngine(int maximumRetries) {
        if (maximumRetries < 0) throw new IllegalArgumentException("maximumRetries cannot be negative");
        this.maximumRetries = maximumRetries;
    }

    public synchronized RecoveryReport recover(
            MissionOutcomeReport outcomes,
            List<Drone> drones,
            List<ResourcePatch> sources,
            GeoPoint hiveLocation,
            Season season,
            FlightSimulationEngine flightEngine,
            ResourceInventory inventory) {
        Objects.requireNonNull(outcomes);
        Objects.requireNonNull(drones);
        Objects.requireNonNull(sources);
        Objects.requireNonNull(hiveLocation);
        Objects.requireNonNull(season);
        Objects.requireNonNull(flightEngine);
        Objects.requireNonNull(inventory);

        Map<String, Drone> dronesById = new HashMap<>();
        drones.forEach(drone -> dronesById.put(drone.id(), drone));

        for (MissionOutcome outcome : outcomes.outcomes()) {
            if (outcome.status() != MissionOutcomeStatus.ABORTED) continue;
            TaskRecovery state = recoveries.computeIfAbsent(outcome.taskId(),
                    ignored -> new TaskRecovery(outcome.droneId(), outcome.resourceType()));
            if (!state.failedDroneId.equals(outcome.droneId())
                    || state.resourceType != outcome.resourceType()) {
                throw new IllegalArgumentException("Task recovery identity changed: " + outcome.taskId());
            }
            reconcileActiveAttempt(state, flightEngine);
            if (state.activeMission != null || state.delivered
                    || state.launchedRetries >= maximumRetries) continue;

            DroneRole requiredRole = roleFor(state.resourceType);
            Set<String> usedDrones = new HashSet<>(state.usedDroneIds);
            usedDrones.add(state.failedDroneId);
            List<Drone> replacements = drones.stream()
                    .filter(Drone::isOperationalAdult)
                    .filter(drone -> !usedDrones.contains(drone.id()))
                    .filter(drone -> drone.canPerform(requiredRole))
                    .sorted(Comparator.comparingDouble(Drone::energy).reversed()
                            .thenComparing(Drone::id))
                    .toList();

            List<ResourcePatch> compatibleSources = sources.stream()
                    .filter(source -> source.type() == state.resourceType)
                    .filter(source -> source.availableQuantity(season) > 0)
                    .filter(source -> !state.usedSourceIds.contains(source.id()))
                    .sorted(Comparator.comparingDouble((ResourcePatch source) ->
                                    hiveLocation.distanceTo(source.location()))
                            .thenComparing(ResourcePatch::id))
                    .toList();

            for (Drone replacement : replacements) {
                boolean launched = false;
                for (ResourcePatch source : compatibleSources) {
                    try {
                        FlightMission mission = flightEngine.launch(
                                replacement, hiveLocation, source, inventory);
                        state.activeMission = mission;
                        state.usedDroneIds.add(replacement.id());
                        state.usedSourceIds.add(source.id());
                        state.launchedRetries++;
                        state.attempts.add(new RecoveryAttempt(outcome.taskId(),
                                state.launchedRetries, state.failedDroneId, replacement.id(),
                                source.id(), RecoveryAttemptStatus.LAUNCHED,
                                "Replacement mission launched", flightEngine.tick()));
                        launched = true;
                        break;
                    } catch (IllegalStateException rejected) {
                        // Try the next source or replacement; the flight engine makes
                        // the final eligibility, route, and energy decision.
                    }
                }
                if (launched) break;
            }
        }
        return report(flightEngine.tick());
    }

    private static void reconcileActiveAttempt(TaskRecovery state, FlightSimulationEngine engine) {
        FlightMission mission = state.activeMission;
        if (mission == null) return;
        RecoveryAttempt previous = state.attempts.get(state.attempts.size() - 1);
        RecoveryAttemptStatus status = switch (mission.status()) {
            case OUTBOUND -> RecoveryAttemptStatus.OUTBOUND;
            case RETURNING -> RecoveryAttemptStatus.RETURNING;
            case COMPLETED -> RecoveryAttemptStatus.COMPLETED;
            case ABORTED -> RecoveryAttemptStatus.ABORTED;
            case RESTING -> throw new IllegalStateException("A flight mission cannot be resting");
        };
        if (status != previous.status()) {
            state.attempts.set(state.attempts.size() - 1,
                    new RecoveryAttempt(previous.taskId(), previous.attemptNumber(),
                            previous.failedDroneId(), previous.replacementDroneId(),
                            previous.sourceId(), status, mission.message(), engine.tick()));
        }
        if (mission.status() == FlightStatus.COMPLETED) {
            state.delivered = true;
            state.activeMission = null;
        } else if (mission.status() == FlightStatus.ABORTED) {
            state.activeMission = null;
        }
    }

    public synchronized RecoveryReport report(long observedTick) {
        if (observedTick < 0) throw new IllegalArgumentException("Tick cannot be negative");
        List<RecoveryAttempt> attempts = recoveries.values().stream()
                .flatMap(state -> state.attempts.stream()).toList();
        int active = (int) recoveries.values().stream()
                .filter(state -> state.activeMission != null).count();
        int completed = (int) recoveries.values().stream().filter(state -> state.delivered).count();
        int exhausted = (int) recoveries.values().stream()
                .filter(state -> !state.delivered && state.activeMission == null
                        && state.launchedRetries >= maximumRetries).count();
        return new RecoveryReport(observedTick, attempts, active, completed, exhausted);
    }

    private static DroneRole roleFor(ResourceType type) {
        return switch (type) {
            case NECTAR -> DroneRole.FORAGING;
            case POLLEN -> DroneRole.POLLEN_COLLECTION;
            case WATER -> DroneRole.WATER_COLLECTION;
            case WAX -> throw new IllegalArgumentException("Wax is produced inside the hive");
        };
    }

    private static final class TaskRecovery {
        final String failedDroneId;
        final ResourceType resourceType;
        final Set<String> usedDroneIds = new HashSet<>();
        final Set<String> usedSourceIds = new HashSet<>();
        final List<RecoveryAttempt> attempts = new ArrayList<>();
        int launchedRetries;
        FlightMission activeMission;
        boolean delivered;

        TaskRecovery(String failedDroneId, ResourceType resourceType) {
            this.failedDroneId = failedDroneId;
            this.resourceType = resourceType;
        }
    }
}

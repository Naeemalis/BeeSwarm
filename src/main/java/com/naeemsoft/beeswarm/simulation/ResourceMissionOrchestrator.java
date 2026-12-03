package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.TaskAssignment;
import com.naeemsoft.beeswarm.domain.TaskDemand;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Connects central work allocation to actual simulated resource missions.
 * Sources are selected by resource compatibility, seasonal availability, and
 * distance from the hive. FlightSimulationEngine remains responsible for route,
 * energy, collision, collection, return, and inventory delivery rules.
 */
public final class ResourceMissionOrchestrator {
    private final SwarmWorkCycle workCycle;

    public ResourceMissionOrchestrator(SwarmWorkCycle workCycle) {
        this.workCycle = Objects.requireNonNull(workCycle);
    }

    public OrchestratedWorkCycleResult execute(
            List<Drone> drones,
            ResourceInventory inventory,
            ColonyResourceTargets targets,
            Map<ResourceType, Double> safetyLevels,
            List<ResourcePatch> sources,
            GeoPoint hiveLocation,
            Season season,
            FlightSimulationEngine flightEngine) {
        Objects.requireNonNull(drones);
        Objects.requireNonNull(inventory);
        Objects.requireNonNull(targets);
        Objects.requireNonNull(safetyLevels);
        Objects.requireNonNull(sources);
        Objects.requireNonNull(hiveLocation);
        Objects.requireNonNull(season);
        Objects.requireNonNull(flightEngine);

        SwarmWorkCycleResult planned = workCycle.execute(drones, inventory, targets, safetyLevels);
        Map<String, Drone> dronesById = new HashMap<>();
        drones.forEach(drone -> dronesById.put(drone.id(), drone));
        Map<String, TaskDemand> demandsById = new HashMap<>();
        planned.plannedDemands().forEach(demand -> demandsById.put(demand.taskId(), demand));

        List<MissionDispatch> dispatches = new ArrayList<>();
        List<FlightMission> launched = new ArrayList<>();
        for (TaskAssignment assignment : planned.assignments()) {
            Drone drone = dronesById.get(assignment.droneId());
            TaskDemand demand = demandsById.get(assignment.taskId());
            if (drone == null || demand == null) {
                if (drone != null) drone.releaseAssignment();
                dispatches.add(new MissionDispatch(assignment.taskId(), assignment.droneId(),
                        resourceFor(assignment.assignedRole()), null, false,
                        "Allocation references a missing drone or task"));
                continue;
            }

            ResourceType type = resourceFor(demand.requiredRole());
            List<ResourcePatch> candidates = sources.stream()
                    .filter(source -> source.type() == type)
                    .filter(source -> source.availableQuantity(season) > 0)
                    .sorted(Comparator.comparingDouble((ResourcePatch source) ->
                                    hiveLocation.distanceTo(source.location()))
                            .thenComparing(ResourcePatch::id))
                    .toList();

            FlightMission mission = null;
            String rejection = "No seasonally available source for " + type;
            ResourcePatch selected = null;
            for (ResourcePatch source : candidates) {
                try {
                    mission = flightEngine.launch(drone, hiveLocation, source, inventory);
                    selected = source;
                    break;
                } catch (IllegalStateException ex) {
                    rejection = ex.getMessage() == null ? "Mission launch rejected" : ex.getMessage();
                }
            }

            if (mission == null) {
                drone.releaseAssignment();
                dispatches.add(new MissionDispatch(assignment.taskId(), drone.id(), type,
                        null, false, rejection));
            } else {
                launched.add(mission);
                dispatches.add(new MissionDispatch(assignment.taskId(), drone.id(), type,
                        selected.id(), true, "Mission launched"));
            }
        }
        return new OrchestratedWorkCycleResult(planned, dispatches, launched);
    }

    private static ResourceType resourceFor(com.naeemsoft.beeswarm.domain.DroneRole role) {
        return switch (role) {
            case FORAGING -> ResourceType.NECTAR;
            case POLLEN_COLLECTION -> ResourceType.POLLEN;
            case WATER_COLLECTION -> ResourceType.WATER;
            case WAX_PRODUCTION, HIVE_MAINTENANCE, GUARDING, NURSING, SCOUTING ->
                    throw new IllegalArgumentException(
                            "Role " + role + " is not an environmental collection flight mission");
        };
    }
}

package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Deterministic central dispatcher using terrain-aware routes and weather-adjusted energy. */
public final class ResourceCollectionEngine {
    private final SimulationConfig config;
    private final PathPlanner pathPlanner;
    private final TerrainMap terrain;
    private final WeatherState weather;
    private final Season season;

    /** Backward-compatible constructor: flat terrain and calm weather. */
    public ResourceCollectionEngine(SimulationConfig config) {
        this(config, new TerrainMap(1.0), WeatherState.calm(), Season.SPRING);
    }

    public ResourceCollectionEngine(SimulationConfig config, TerrainMap terrain, WeatherState weather) {
        this(config, terrain, weather, Season.SPRING);
    }

    public ResourceCollectionEngine(SimulationConfig config, TerrainMap terrain,
                                    WeatherState weather, Season season) {
        this.config = Objects.requireNonNull(config);
        this.pathPlanner = new PathPlanner();
        this.terrain = Objects.requireNonNull(terrain);
        this.weather = Objects.requireNonNull(weather);
        this.season = Objects.requireNonNull(season);
    }

    public List<TripResult> collect(GeoPoint hiveLocation, List<Drone> drones,
                                    List<ResourcePatch> patches, ResourceInventory inventory) {
        Objects.requireNonNull(hiveLocation);
        Objects.requireNonNull(drones);
        Objects.requireNonNull(patches);
        Objects.requireNonNull(inventory);
        List<Drone> available = drones.stream()
                .filter(Drone::isOperationalAdult)
                .filter(d -> d.energy() >= config.minimumReturnEnergy())
                .sorted(Comparator.comparing(Drone::id)).toList();
        List<ResourcePatch> orderedPatches = patches.stream()
                .sorted(Comparator.comparing(ResourcePatch::id)).toList();
        List<TripResult> results = new ArrayList<>();
        int droneIndex = 0;
        for (ResourcePatch patch : orderedPatches) {
            if (patch.availableQuantity(season) <= 0 || available.isEmpty()) continue;
            DroneRole role = roleFor(patch);
            Drone selected = null;
            for (int i = 0; i < available.size(); i++) {
                Drone candidate = available.get((droneIndex + i) % available.size());
                if (candidate.canPerform(role) && candidate.energy() >= config.minimumReturnEnergy()) {
                    selected = candidate;
                    droneIndex = (droneIndex + i + 1) % available.size();
                    break;
                }
            }
            if (selected == null) {
                results.add(new TripResult("-", patch.id(), patch.type(), 0, 0, 0, false, "No eligible available adult drone"));
                continue;
            }

            PlannedRoute route = pathPlanner.plan(hiveLocation, patch.location(), terrain, weather);
            if (route == null) {
                results.add(new TripResult(selected.id(), patch.id(), patch.type(), 0, 0, 0, false,
                        "No safe route: terrain blocks all paths"));
                continue;
            }
            double roundTripDistance = route.distance() * 2.0;
            double energyCost = roundTripDistance * config.energyPerDistanceUnit() * route.energyMultiplier();
            if (selected.energy() - energyCost < config.minimumReturnEnergy()) {
                results.add(new TripResult(selected.id(), patch.id(), patch.type(), roundTripDistance, 0, 0, false,
                        "Insufficient energy reserve for safe return under current route and weather"));
                continue;
            }
            double collected = patch.harvest(config.collectionPerTrip(), season);
            if (collected <= 0) {
                results.add(new TripResult(selected.id(), patch.id(), patch.type(), roundTripDistance, 0, 0, false, "Resource source depleted"));
                continue;
            }
            selected.consumeEnergy(energyCost);
            inventory.deposit(patch.type(), collected);
            results.add(new TripResult(selected.id(), patch.id(), patch.type(), roundTripDistance, energyCost, collected,
                    true, "Returned safely; terrain-aware route and weather cost applied"));
        }
        return List.copyOf(results);
    }

    private static DroneRole roleFor(ResourcePatch patch) {
        return switch (patch.type()) {
            case NECTAR -> DroneRole.FORAGING;
            case POLLEN -> DroneRole.POLLEN_COLLECTION;
            case WATER -> DroneRole.WATER_COLLECTION;
            case WAX -> DroneRole.WAX_PRODUCTION;
        };
    }
}

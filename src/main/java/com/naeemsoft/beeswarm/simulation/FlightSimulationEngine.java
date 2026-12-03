package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tick-based flight simulator. The central engine launches missions, advances waypoints,
 * prevents near-collisions, consumes energy during movement, and deposits cargo only
 * after the drone reaches the hive.
 */
public final class FlightSimulationEngine {
    private final SimulationConfig config;
    private final TerrainMap terrain;
    private final WeatherState weather;
    private final Season season;
    private final double maxDistancePerTick;
    private final double minimumSeparation;
    private final PathPlanner planner = new PathPlanner();
    private final List<FlightMission> missions = new ArrayList<>();
    private long tick;

    public FlightSimulationEngine(SimulationConfig config, TerrainMap terrain,
                                  WeatherState weather, Season season,
                                  double maxDistancePerTick, double minimumSeparation) {
        this.config = Objects.requireNonNull(config);
        this.terrain = Objects.requireNonNull(terrain);
        this.weather = Objects.requireNonNull(weather);
        this.season = Objects.requireNonNull(season);
        if (!Double.isFinite(maxDistancePerTick) || maxDistancePerTick <= 0
                || !Double.isFinite(minimumSeparation) || minimumSeparation < 0) {
            throw new IllegalArgumentException("Invalid flight movement configuration");
        }
        this.maxDistancePerTick = maxDistancePerTick;
        this.minimumSeparation = minimumSeparation;
    }

    public synchronized FlightMission launch(Drone drone, GeoPoint hiveLocation,
                                             ResourcePatch source, ResourceInventory inventory) {
        Objects.requireNonNull(drone);
        Objects.requireNonNull(hiveLocation);
        Objects.requireNonNull(source);
        Objects.requireNonNull(inventory);
        DroneRole role = roleFor(source);
        boolean alreadyAllocated = drone.status() == com.naeemsoft.beeswarm.domain.OperationalStatus.ASSIGNED
                && drone.currentRole() == role;
        if (!drone.isOperationalAdult() && !alreadyAllocated) {
            throw new IllegalStateException("Only available or correctly allocated mature adult drones can fly");
        }
        if (source.availableQuantity(season) <= 0) throw new IllegalStateException("Resource source is unavailable this season");
        if (missions.stream().anyMatch(m -> m.drone() == drone
                && (m.status() == FlightStatus.OUTBOUND || m.status() == FlightStatus.RETURNING))) {
            throw new IllegalStateException("Drone already has an active mission");
        }
        if (!drone.canPerform(role)) throw new IllegalStateException("Drone lacks capability for " + role);

        PlannedRoute outbound = planner.plan(hiveLocation, source.location(), terrain, weather);
        PlannedRoute inbound = planner.plan(source.location(), hiveLocation, terrain, weather);
        if (outbound == null || inbound == null) throw new IllegalStateException("No safe outbound and return route");
        double reserveCost = (outbound.distance() + inbound.distance())
                * config.energyPerDistanceUnit()
                * weather.maximumDirectionalEnergyMultiplier();
        if (drone.energy() - reserveCost < config.minimumReturnEnergy()) {
            throw new IllegalStateException("Insufficient energy for complete mission and safe-return reserve");
        }
        if (!alreadyAllocated) drone.assign(role);
        FlightMission mission = new FlightMission(drone, source, config.collectionPerTrip(),
                hiveLocation, outbound.waypoints());
        missions.add(mission);
        return mission;
    }

    public synchronized FlightStepResult step(ResourceInventory inventory) {
        Objects.requireNonNull(inventory);
        tick++;
        List<FlightMission> active = missions.stream()
                .filter(m -> m.status() == FlightStatus.OUTBOUND || m.status() == FlightStatus.RETURNING)
                .sorted(Comparator.comparing(m -> m.drone().id())).toList();
        List<GeoPoint> proposed = new ArrayList<>();
        for (FlightMission mission : active) proposed.add(proposeNext(mission));

        // Deterministic right-of-way: missions are ordered by drone ID. A later
        // drone yields if its proposed position conflicts with an accepted move.
        Set<Integer> held = new HashSet<>();
        List<GeoPoint[]> acceptedTrajectories = new ArrayList<>();
        for (int i = 0; i < active.size(); i++) {
            FlightMission candidateMission = active.get(i);
            GeoPoint start = candidateMission.position();
            GeoPoint end = proposed.get(i);
            boolean conflict = false;
            for (GeoPoint[] accepted : acceptedTrajectories) {
                if (synchronousSeparation(start, end, accepted[0], accepted[1]) < minimumSeparation) {
                    conflict = true;
                    break;
                }
            }
            if (conflict) {
                held.add(i);
                // A yielding drone remains physically present at its current position.
                acceptedTrajectories.add(new GeoPoint[]{start, start});
            } else {
                acceptedTrajectories.add(new GeoPoint[]{start, end});
            }
        }

        List<String> moved = new ArrayList<>(), waiting = new ArrayList<>(), completed = new ArrayList<>();
        for (int i = 0; i < active.size(); i++) {
            FlightMission mission = active.get(i);
            if (held.contains(i)) {
                waiting.add(mission.drone().id());
                continue;
            }
            GeoPoint next = proposed.get(i);
            double distance = mission.position().distanceTo(next);
            if (distance > 0) {
                double multiplier = weather.energyMultiplier(next.x() - mission.position().x(),
                        next.y() - mission.position().y());
                double energy = distance * config.energyPerDistanceUnit() * multiplier;
                if (mission.drone().energy() - energy < 0) {
                    mission.setStatus(FlightStatus.ABORTED, "Energy depleted before reaching next waypoint");
                    mission.drone().releaseAssignment();
                    waiting.add(mission.drone().id());
                    continue;
                }
                mission.moveTo(next, distance, energy);
                moved.add(mission.drone().id());
            }
            if (distanceTo(next, mission.route().get(mission.waypointIndex())) < 1e-8) {
                mission.advanceWaypoint();
            }
            // If the remaining battery can no longer cover a safe return plus reserve,
            // abandon the outbound collection leg and immediately route back to the hive.
            if (mission.status() == FlightStatus.OUTBOUND
                    && mission.waypointIndex() < mission.route().size()) {
                PlannedRoute emergencyReturn = planner.plan(mission.position(),
                        mission.hiveLocation(), terrain, weather);
                if (emergencyReturn == null) {
                    mission.setStatus(FlightStatus.ABORTED, "No safe return route after energy warning");
                    mission.drone().releaseAssignment();
                    waiting.add(mission.drone().id());
                    continue;
                }
                double requiredReturnEnergy = emergencyReturn.distance()
                        * config.energyPerDistanceUnit()
                        * weather.maximumDirectionalEnergyMultiplier()
                        + config.minimumReturnEnergy();
                if (mission.drone().energy() <= requiredReturnEnergy) {
                    mission.collect(0);
                    mission.setRoute(emergencyReturn.waypoints());
                    mission.setStatus(FlightStatus.RETURNING, "Energy reserve reached; returning without collection");
                }
            }
            if (mission.waypointIndex() >= mission.route().size()) {
                if (mission.status() == FlightStatus.OUTBOUND) {
                    double collected = mission.source().harvest(mission.requestedQuantity(), season);
                    mission.collect(collected);
                    PlannedRoute inbound = planner.plan(mission.position(), mission.hiveLocation(), terrain, weather);
                    if (inbound == null) {
                        mission.setStatus(FlightStatus.ABORTED, "Return route became unavailable");
                        mission.drone().releaseAssignment();
                    } else {
                        mission.setRoute(inbound.waypoints());
                        mission.setStatus(FlightStatus.RETURNING, "Resource collected; returning to hive");
                    }
                } else if (mission.status() == FlightStatus.RETURNING) {
                    inventory.deposit(mission.resourceType(), mission.deliveredQuantity());
                    mission.setStatus(FlightStatus.COMPLETED, "Returned to hive; cargo delivered");
                    mission.drone().releaseAssignment();
                    completed.add(mission.drone().id());
                }
            }
        }
        return new FlightStepResult(tick, moved, waiting, completed);
    }

    public synchronized void restAvailableDrones(List<Drone> drones) {
        for (Drone drone : drones) {
            if (drone.status() == com.naeemsoft.beeswarm.domain.OperationalStatus.AVAILABLE
                    && drone.isOperationalAdult()) {
                drone.restAndRecover(config.energyRecoveryPerRestStep());
            }
        }
    }

    public synchronized List<FlightMission> missions() { return List.copyOf(missions); }
    public synchronized long tick() { return tick; }

    private GeoPoint proposeNext(FlightMission mission) {
        GeoPoint target = mission.route().get(mission.waypointIndex());
        double distance = mission.position().distanceTo(target);
        if (distance <= maxDistancePerTick) return target;
        double ratio = maxDistancePerTick / distance;
        return new GeoPoint(
                mission.position().x() + (target.x() - mission.position().x()) * ratio,
                mission.position().y() + (target.y() - mission.position().y()) * ratio,
                mission.position().elevation() + (target.elevation() - mission.position().elevation()) * ratio);
    }

    private static double distanceTo(GeoPoint a, GeoPoint b) { return a.distanceTo(b); }

    /** Minimum 3D separation at the same normalized time during two linear tick movements. */
    private static double synchronousSeparation(GeoPoint a0, GeoPoint a1,
                                                GeoPoint b0, GeoPoint b1) {
        double rx = a0.x() - b0.x(), ry = a0.y() - b0.y();
        double rz = a0.elevation() - b0.elevation();
        double vx = (a1.x() - a0.x()) - (b1.x() - b0.x());
        double vy = (a1.y() - a0.y()) - (b1.y() - b0.y());
        double vz = (a1.elevation() - a0.elevation())
                - (b1.elevation() - b0.elevation());
        double speedSquared = vx * vx + vy * vy + vz * vz;
        double time = speedSquared == 0 ? 0
                : Math.max(0, Math.min(1, -(rx * vx + ry * vy + rz * vz) / speedSquared));
        double dx = rx + time * vx, dy = ry + time * vy, dz = rz + time * vz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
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

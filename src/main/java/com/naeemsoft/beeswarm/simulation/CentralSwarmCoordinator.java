package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.domain.DroneRole;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Central command-side communication and dispatch helper. It accepts telemetry only
 * through delivered packets and refuses dispatch when the central link is unavailable.
 */
public final class CentralSwarmCoordinator {
    public static final String CENTRAL_ID = "CENTRAL";
    private final CentralCommunicationBus bus;
    private final Map<String, DroneTelemetry> latestTelemetry = new LinkedHashMap<>();

    public CentralSwarmCoordinator(CentralCommunicationBus bus) {
        this.bus = Objects.requireNonNull(bus);
    }

    public CommunicationMessage reportTelemetry(Drone drone, GeoPoint position, long tick) {
        Objects.requireNonNull(drone);
        DroneTelemetry telemetry = new DroneTelemetry(drone.id(), position, drone.energy(),
                drone.status().name(), tick);
        String payload = telemetry.droneId() + "|" + telemetry.position().x() + "|"
                + telemetry.position().y() + "|" + telemetry.position().elevation() + "|"
                + telemetry.energy() + "|" + telemetry.operationalState() + "|"
                + telemetry.reportedAtTick();
        return bus.send(drone.id(), CENTRAL_ID, CommunicationType.POSITION_REPORT, payload);
    }

    /** Called only with packets actually delivered by the communication bus. */
    public void receive(List<CommunicationMessage> delivered) {
        for (CommunicationMessage message : delivered) {
            if (message.type() != CommunicationType.POSITION_REPORT
                    || !CENTRAL_ID.equals(message.recipientId())) continue;
            String[] fields = message.payload().split("\\|", -1);
            if (fields.length != 7) continue;
            try {
                DroneTelemetry telemetry = new DroneTelemetry(fields[0],
                        new GeoPoint(Double.parseDouble(fields[1]), Double.parseDouble(fields[2]),
                                Double.parseDouble(fields[3])),
                        Double.parseDouble(fields[4]), fields[5], Long.parseLong(fields[6]));
                DroneTelemetry previous = latestTelemetry.get(telemetry.droneId());
                if (previous == null || telemetry.reportedAtTick() >= previous.reportedAtTick()) {
                    latestTelemetry.put(telemetry.droneId(), telemetry);
                }
            } catch (IllegalArgumentException ignored) {
                // Malformed or non-finite telemetry is discarded, never used for dispatch.
            }
        }
    }

    public Optional<Drone> selectDrone(List<Drone> candidates, Map<String, DroneRole> requiredRoles,
                                       GeoPoint target, double minimumEnergy,
                                       long nowTick, long maxTelemetryAge) {
        if (!bus.centralLinkAvailable()) return Optional.empty();
        Objects.requireNonNull(candidates);
        Objects.requireNonNull(requiredRoles);
        Objects.requireNonNull(target);
        if (minimumEnergy < 0 || maxTelemetryAge < 0) throw new IllegalArgumentException("Invalid dispatch constraints");

        return candidates.stream()
                .filter(Drone::isOperationalAdult)
                .filter(drone -> requiredRoles.containsKey(drone.id())
                        && drone.canPerform(requiredRoles.get(drone.id())))
                .filter(drone -> drone.energy() >= minimumEnergy)
                .filter(drone -> {
                    DroneTelemetry telemetry = latestTelemetry.get(drone.id());
                    return telemetry != null && nowTick >= telemetry.reportedAtTick()
                            && nowTick - telemetry.reportedAtTick() <= maxTelemetryAge
                            && "AVAILABLE".equals(telemetry.operationalState())
                            && telemetry.energy() >= minimumEnergy;
                })
                .min(Comparator.comparingDouble((Drone drone) ->
                        latestTelemetry.get(drone.id()).position().distanceTo(target)
                                + (100.0 - latestTelemetry.get(drone.id()).energy()) * 0.05)
                        .thenComparing(Drone::id));
    }

    public Map<String, DroneTelemetry> latestTelemetry() { return Map.copyOf(latestTelemetry); }
    public boolean canDispatch() { return bus.centralLinkAvailable(); }
}

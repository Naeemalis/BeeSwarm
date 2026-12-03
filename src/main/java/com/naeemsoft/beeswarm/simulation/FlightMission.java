package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.Drone;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.List;
import java.util.Objects;

/** Mutable, auditable state for one drone's flight mission. */
public final class FlightMission {
    private final Drone drone;
    private final ResourcePatch source;
    private final ResourceType resourceType;
    private final double requestedQuantity;
    private final GeoPoint hiveLocation;
    private GeoPoint position;
    private List<GeoPoint> route;
    private int waypointIndex;
    private FlightStatus status;
    private double deliveredQuantity;
    private double distanceTravelled;
    private double energySpent;
    private String message;

    FlightMission(Drone drone, ResourcePatch source, double requestedQuantity,
                  GeoPoint hiveLocation, List<GeoPoint> outboundRoute) {
        this.drone = Objects.requireNonNull(drone);
        this.source = Objects.requireNonNull(source);
        this.resourceType = source.type();
        this.requestedQuantity = requestedQuantity;
        this.hiveLocation = Objects.requireNonNull(hiveLocation);
        this.position = hiveLocation;
        this.route = List.copyOf(outboundRoute);
        this.waypointIndex = 1;
        this.status = FlightStatus.OUTBOUND;
        this.message = "Mission launched";
    }

    public Drone drone() { return drone; }
    public ResourcePatch source() { return source; }
    public ResourceType resourceType() { return resourceType; }
    public double requestedQuantity() { return requestedQuantity; }
    public GeoPoint hiveLocation() { return hiveLocation; }
    public GeoPoint position() { return position; }
    public List<GeoPoint> route() { return route; }
    public int waypointIndex() { return waypointIndex; }
    public FlightStatus status() { return status; }
    public double deliveredQuantity() { return deliveredQuantity; }
    public double distanceTravelled() { return distanceTravelled; }
    public double energySpent() { return energySpent; }
    public String message() { return message; }

    void moveTo(GeoPoint next, double distance, double energy) {
        position = next;
        distanceTravelled += distance;
        energySpent += energy;
        drone.consumeEnergy(energy);
    }

    void setRoute(List<GeoPoint> nextRoute) {
        route = List.copyOf(nextRoute);
        waypointIndex = 1;
    }

    void advanceWaypoint() { waypointIndex++; }
    void collect(double quantity) { deliveredQuantity = quantity; }
    void setStatus(FlightStatus next, String detail) { status = next; message = detail; }
}

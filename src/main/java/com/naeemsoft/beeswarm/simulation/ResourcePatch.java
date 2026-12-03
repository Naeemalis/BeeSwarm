package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.Objects;

/** A finite environmental deposit. Wax is produced by adult workers, not harvested from a field. */
public final class ResourcePatch {
    private final String id;
    private final ResourceType type;
    private final GeoPoint location;
    private double quantity;

    public ResourcePatch(String id, ResourceType type, GeoPoint location, double quantity) {
        this.id = Objects.requireNonNull(id);
        this.type = Objects.requireNonNull(type);
        this.location = Objects.requireNonNull(location);
        if (type == ResourceType.WAX) throw new IllegalArgumentException("Wax is produced in the hive, not collected from an environmental patch");
        if (id.isBlank() || !Double.isFinite(quantity) || quantity < 0) throw new IllegalArgumentException("Invalid resource patch");
        this.quantity = quantity;
    }
    public synchronized double harvest(double requested) {
        if (!Double.isFinite(requested) || requested < 0) throw new IllegalArgumentException("Invalid harvest amount");
        double collected = Math.min(quantity, requested);
        quantity -= collected;
        return collected;
    }
    public String id() { return id; }
    public ResourceType type() { return type; }
    public GeoPoint location() { return location; }
    public synchronized double quantity() { return quantity; }
}

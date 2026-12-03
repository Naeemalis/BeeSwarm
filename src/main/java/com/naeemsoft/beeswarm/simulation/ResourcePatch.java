package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.Objects;

/** A finite environmental deposit with season-dependent accessible abundance. */
public final class ResourcePatch {
    private final String id;
    private final ResourceType type;
    private final GeoPoint location;
    private final SeasonalResourceProfile seasonalProfile;
    private double quantity;

    public ResourcePatch(String id, ResourceType type, GeoPoint location, double quantity) {
        this(id, type, location, quantity, SeasonalResourceProfile.constant());
    }

    public ResourcePatch(String id, ResourceType type, GeoPoint location, double quantity,
                         SeasonalResourceProfile seasonalProfile) {
        this.id = Objects.requireNonNull(id);
        this.type = Objects.requireNonNull(type);
        this.location = Objects.requireNonNull(location);
        this.seasonalProfile = Objects.requireNonNull(seasonalProfile);
        if (type == ResourceType.WAX) throw new IllegalArgumentException(
                "Wax is produced in the hive, not collected from an environmental patch");
        if (id.isBlank() || !Double.isFinite(quantity) || quantity < 0)
            throw new IllegalArgumentException("Invalid resource patch");
        this.quantity = quantity;
    }

    public synchronized double harvest(double requested) {
        return harvest(requested, Season.SPRING);
    }

    public synchronized double harvest(double requested, Season season) {
        if (!Double.isFinite(requested) || requested < 0)
            throw new IllegalArgumentException("Invalid harvest amount");
        double accessible = quantity * seasonalProfile.factor(season);
        double collected = Math.min(accessible, requested);
        quantity -= collected;
        return collected;
    }

    public synchronized double availableQuantity(Season season) {
        return quantity * seasonalProfile.factor(season);
    }

    public String id() { return id; }
    public ResourceType type() { return type; }
    public GeoPoint location() { return location; }
    public synchronized double quantity() { return quantity; }
    public SeasonalResourceProfile seasonalProfile() { return seasonalProfile; }
}

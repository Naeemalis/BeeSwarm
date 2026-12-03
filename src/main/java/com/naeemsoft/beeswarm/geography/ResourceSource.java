package com.naeemsoft.beeswarm.geography;

import com.naeemsoft.beeswarm.resources.ResourceType;
import java.util.Objects;

/** A mapped flower field or water source with finite renewable/non-renewable stock. */
public record ResourceSource(String id, ResourceType type, GeoPoint location, double availableAmount) {
    public ResourceSource {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(location);
        if (id.isBlank() || !Double.isFinite(availableAmount) || availableAmount < 0) {
            throw new IllegalArgumentException("Invalid resource source");
        }
    }
}

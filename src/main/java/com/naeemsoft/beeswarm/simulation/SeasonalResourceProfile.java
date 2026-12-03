package com.naeemsoft.beeswarm.simulation;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Seasonal fraction of a patch's remaining stock that is accessible for collection. */
public final class SeasonalResourceProfile {
    private final Map<Season, Double> factors;

    public SeasonalResourceProfile(Map<Season, Double> factors) {
        Objects.requireNonNull(factors);
        EnumMap<Season, Double> copy = new EnumMap<>(Season.class);
        for (Season season : Season.values()) {
            double factor = factors.getOrDefault(season, 1.0);
            if (!Double.isFinite(factor) || factor < 0 || factor > 1) {
                throw new IllegalArgumentException("Seasonal factors must be between 0 and 1");
            }
            copy.put(season, factor);
        }
        this.factors = Map.copyOf(copy);
    }

    public static SeasonalResourceProfile constant() {
        return new SeasonalResourceProfile(Map.of());
    }

    public double factor(Season season) {
        return factors.get(Objects.requireNonNull(season));
    }
}

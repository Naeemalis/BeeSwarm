package com.naeemsoft.beeswarm.hive;

import java.util.Objects;

/** Physical/simulated hive with a bounded worker population. */
public record Hive(String id, String colonyId, int capacity) {
    public Hive {
        Objects.requireNonNull(id);
        Objects.requireNonNull(colonyId);
        if (id.isBlank() || colonyId.isBlank() || capacity <= 0) {
            throw new IllegalArgumentException("Invalid hive definition");
        }
    }
}

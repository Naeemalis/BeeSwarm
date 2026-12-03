package com.naeemsoft.beeswarm.colony;

import com.naeemsoft.beeswarm.hive.Hive;
import java.util.List;
import java.util.Objects;

/** A colony is the top-level biological unit and may manage one or more hives. */
public record Colony(String id, String name, List<Hive> hives) {
    public Colony {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        hives = List.copyOf(hives);
        if (id.isBlank() || name.isBlank() || hives.isEmpty()) {
            throw new IllegalArgumentException("A colony needs an id, name, and at least one hive");
        }
    }
}

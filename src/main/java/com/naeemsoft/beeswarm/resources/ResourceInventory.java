package com.naeemsoft.beeswarm.resources;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Non-negative colony inventory; all quantities use abstract simulation units. */
public final class ResourceInventory {
    private final EnumMap<ResourceType, Double> quantities = new EnumMap<>(ResourceType.class);

    public ResourceInventory() {
        for (ResourceType type : ResourceType.values()) quantities.put(type, 0.0);
    }

    public synchronized void deposit(ResourceType type, double amount) {
        validateAmount(amount);
        quantities.merge(type, amount, Double::sum);
    }

    public synchronized boolean consume(ResourceType type, double amount) {
        validateAmount(amount);
        double available = quantities.get(type);
        if (available + 1e-9 < amount) return false;
        quantities.put(type, Math.max(0, available - amount));
        return true;
    }

    public synchronized double quantity(ResourceType type) {
        return quantities.get(type);
    }

    public synchronized Map<ResourceType, Double> snapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(quantities));
    }

    private static void validateAmount(double amount) {
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Amount must be finite and non-negative");
    }
}

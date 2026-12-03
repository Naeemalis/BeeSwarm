package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.resources.ResourceType;

/** Auditable result of one resource-gathering trip. */
public record TripResult(String droneId, String sourceId, ResourceType resourceType,
                         double distance, double energySpent, double quantityDelivered,
                         boolean successful, String reason) { }

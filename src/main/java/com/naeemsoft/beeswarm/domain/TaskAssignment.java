package com.naeemsoft.beeswarm.domain;

/** Auditable result of a central allocation decision. */
public record TaskAssignment(String taskId, String droneId, DroneRole assignedRole, double score,
                             boolean primaryRole, String rationale) { }

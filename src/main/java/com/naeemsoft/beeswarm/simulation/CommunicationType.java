package com.naeemsoft.beeswarm.simulation;

/** Message categories exchanged with the central swarm controller. */
public enum CommunicationType {
    HEARTBEAT, POSITION_REPORT, STATUS_REPORT, TASK_ASSIGNMENT, TASK_ACKNOWLEDGEMENT,
    RESOURCE_ALERT, EMERGENCY, LINK_STATUS
}

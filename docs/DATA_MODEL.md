# BeeSwarm — Conceptual Data Model

This is a logical model. Physical database technology and exact column types will be selected during implementation.

## Core entities

| Entity | Key fields | Purpose |
|---|---|---|
| Colony | colony_id, name, status | Top-level simulated community |
| Hive | hive_id, colony_id, location, capacity, status | Colony home and resource store |
| Drone | drone_id, hive_id, lifecycle_state, energy, health, location, availability | Stable identity and current state |
| LifecycleRecord | drone_id, age_hours, development_stage, maturity, updated_at | Development and age history |
| Capability | capability_id, name, minimum_level | Capability catalogue |
| DroneCapability | drone_id, capability_id, level | Individual proficiency |
| Role | role_id, name, task_domain | Primary and alternative work roles |
| DroneRole | drone_id, primary_role_id, current_role_id | Hybrid role configuration |
| TaskDemand | task_id, hive_id, role_id, priority, quantity, deadline | Colony work requirement |
| TaskAssignment | assignment_id, drone_id, task_id, score, status | Allocation decision |
| SwarmGroup | group_id, task_id, leader_drone_id, status | Dynamic task group |
| GroupMember | group_id, drone_id, membership_state | Group membership |
| ResourcePatch | patch_id, resource_type, location, remaining_quantity, quality | Finite environmental nectar/pollen/water deposit |
| HiveInventory | hive_id, resource_type, quantity, capacity | Stored colony resources |
| ResourceTrip | trip_id, drone_id, patch_id, distance, energy_cost, delivered_quantity, outcome | Auditable gathering and return |
| EnvironmentState | timestamp, weather, temperature, hazard_flags | Environmental snapshot |
| CommunicationMessage | message_id, sender_id, receiver_id, type, sent_at, delivered_at, status | Simulated communication |
| ConstraintEvent | event_id, category, severity, source, affected_scope, status | Constraint occurrence |
| MitigationAction | action_id, event_id, action_type, outcome | Response and recovery |
| SimulationRun | run_id, seed, configuration, started_at, ended_at | Reproducible experiment |
| SimulationEvent | event_id, run_id, time, entity_type, entity_id, event_type, payload | Event history |

## Relationship rules
- One colony may contain multiple hives.
- Each drone has one stable identity and one current lifecycle state.
- A drone has one primary role; its current assignment may temporarily use an eligible alternative role.
- A drone may have many capabilities and historical assignments.
- A task demand may be fulfilled by multiple drones.
- A dynamic group contains multiple drones and has a designated leader while active.
- Environmental resource patches are separate from hive inventory.
- Collection decreases patch stock and increases hive inventory only after a successful simulated return.
- Nectar, pollen, and water are collected from environmental sources. Wax is produced by adult workers within the hive.
- Constraint events may affect drones, groups, hives, resources, or the entire colony.
- Every simulation run should own its event history and random seed.

## Integrity invariants
1. Drone identifiers never change when roles or groups change.
2. Immature drones cannot receive adult operational assignments.
3. A drone cannot hold two conflicting active assignments.
4. An assignment must satisfy capability, energy, availability, and safety gates.
5. Resource quantities cannot become negative.
6. A resource is credited to hive inventory only after successful return/transfer.
7. Every reassignment and lifecycle transition is auditable.

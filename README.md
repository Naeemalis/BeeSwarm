# BeeSwarm

**Biological Intelligence Inspired Drone Swarm Simulation System**

BeeSwarm is a Java-based, software-first simulation of a biologically inspired drone colony. Each simulated bee is represented by exactly one drone entity. The first target is a deterministic, testable simulation core—not physical drone control.

## Approved operating model

- Simulation first; physical drone control is out of scope.
- Centralized command and coordination.
- Hierarchical group leadership with dynamic task-oriented groups.
- Hybrid roles: each drone has a primary role and may receive a qualified alternative role.
- Flexible lifecycle and adult-worker task transitions based on readiness and colony demand.
- General colony operations: nectar, pollen and water collection, hive maintenance, wax production, and safe threat detection/avoidance.

## Technology foundation

- Java 21 toolchain (initial target).
- Gradle build system.
- JUnit 5 automated tests.
- Domain and simulation core remain independent from any future visualization framework.

## Current implementation

- Validated drone, role, lifecycle, task-demand, and assignment models.
- Biological lifecycle engine and configurable development rules.
- Dynamic Biological Role Allocation Algorithm (DBRAA), including eligibility gates, weighted suitability scoring, primary-role preference, and deterministic tie-breaking.
- Colony and hive domain models.
- Dynamic role-based group formation with deterministic hierarchical leader selection.
- Resource inventory for nectar, pollen, water, and wax, with non-negative stock enforcement.
- Geospatial coordinates and typed resource-source models.
- Unit tests for lifecycle, allocation, group formation, and resource inventory.

## Build and run

Requires JDK 21 and Gradle.

```bash
gradle test
gradle run
```

## Project documents

- [Software Requirements Specification](docs/SRS.md)
- [System Architecture](docs/ARCHITECTURE.md)
- [Data Model](docs/DATA_MODEL.md)
- [Constraints and Risk Model](docs/CONSTRAINTS.md)

## Development sequence

Next: connect the colony, resource, geography, and group models through a deterministic simulation step; then add terrain, environment, communication, constraints, scenario metrics, and visualization. No physical-drone integration or merge to `main` is included in this work.

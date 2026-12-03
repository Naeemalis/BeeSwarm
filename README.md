# BeeSwarm

**Biological Intelligence Inspired Drone Swarm Simulation System**

BeeSwarm is a Java-based, software-first simulation of a biologically inspired drone colony. Each simulated bee is represented by exactly one drone entity. The first target is a deterministic, testable simulation core—not physical drone control.

## Approved operating model
- Simulation first; physical drone control is out of scope.
- Centralized command and coordination with hierarchical leadership and dynamic task groups.
- Hybrid roles: each drone has a primary role and may receive a qualified alternative role.
- Flexible lifecycle and adult-worker task transitions based on readiness and colony demand.
- Nectar, pollen, and water are collected from environmental sources; wax is produced by adult workers in the hive.

## Technology foundation
- Java 21 toolchain (initial target), Gradle, and JUnit 5.
- Core domain and simulation logic remain independent from future visualization.

## Current implementation
- Drone, role, lifecycle, task-demand, and assignment domain models.
- Biological lifecycle engine and configurable development rules.
- DBRAA role allocation with eligibility gates, weighted scoring, primary-role preference, and deterministic tie-breaking.
- Colony/hive models and dynamic role-based groups with hierarchical leader selection.
- Non-negative hive resource inventory.
- Geospatial coordinates and finite environmental resource patches.
- Deterministic resource-trip engine: central drone selection, role eligibility, round-trip distance, energy reserve checks, source depletion, energy cost, and delivery to hive inventory only after a successful return.
- Wax is explicitly not treated as a field resource; it is produced in the hive.
- Automated tests for lifecycle, allocation, groups, inventory, and safe resource trips.
- CLI scenario demonstrates task allocation and collection trips.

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

## Next development step
Add terrain-aware routing, weather and hazard effects, explicit drone position/state transitions, rest and energy recovery, and a full simulation clock/event log. No physical-drone integration or merge to `main` is included.

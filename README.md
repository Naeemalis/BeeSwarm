# BeeSwarm

**Biological Intelligence Inspired Drone Swarm Simulation System**

BeeSwarm is a Java-based, software-first simulation of a biologically inspired drone colony. Each simulated bee is represented by one drone entity. The system is designed to model colony organization, biological lifecycle, flexible work allocation, resource discovery and collection, hive operations, communication, environmental constraints, and safety-oriented threat response.

## Approved operating model

- Simulation first; physical drone control is out of scope.
- Centralized command and coordination.
- Hierarchical group leadership with dynamic group formation.
- Hybrid roles: each drone has a primary role and may receive a qualified alternative role.
- Flexible lifecycle and adult-worker task transitions based on readiness and colony demand.
- General colony operations: nectar, pollen and water collection, hive maintenance, wax production, and safe threat detection/avoidance.

## Technology foundation

- Java 21 LTS toolchain (initial target).
- Gradle build system.
- JUnit 5 automated tests.
- Domain and simulation core are kept independent from any future visualization framework.

## Current implementation

The first executable foundation includes:
- Validated drone, role, lifecycle, task-demand, and assignment domain models.
- Configurable biological development timing.
- Dynamic Biological Role Allocation Algorithm (DBRAA) with hard eligibility checks, weighted suitability scoring, primary-role preference, and deterministic tie-breaking.
- A small command-line allocation scenario.
- Unit tests for lifecycle readiness and hybrid-role allocation.

## Build and run

Requires JDK 21.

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

Complete and validate the simulation core first; then add resources, geography, groups, communications, constraints, reproducible scenarios, and finally visualization. No physical-drone integration or merge to `main` is part of this foundation step.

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
- Deterministic resource-trip engine: central drone selection, role eligibility, terrain-aware A* routing around blocked cells, round-trip distance, weather-adjusted energy reserve checks, source depletion, and delivery to hive inventory only after a successful return.
- Sparse terrain grid with elevation and obstacle cells; diagonal corner-cutting is prevented.
- Weather snapshot with wind, precipitation, and visibility effects; round-trip wind cost averages outbound and inbound conditions.
- Seasonal nectar, pollen, and water availability profiles for spring, summer, autumn, and winter.
- Tick-based flight simulation with per-step position updates, incremental energy use, outbound/return mission states, and cargo delivery only after arrival at the hive.
- Synchronized 3D trajectory separation checks to prevent crossing-path collisions, with deterministic right-of-way and stationary-yield handling.
- Emergency low-energy return without harvesting, full round-trip reserve checks, and idle drone rest/recovery.
- Central communication bus with configurable tick latency, reproducible packet loss, and simulated central-link outages.
- Central telemetry registry and dispatch selection using only fresh delivered position/energy reports; dispatch is blocked while the central link is down.
- Demand-driven colony work planning: nectar, pollen, and water stock deficits become prioritized collection-trip tasks, with unsafe areas withheld from dispatch.
- Integrated central work cycle: DBRAA allocation, dynamic hierarchical group formation, and performance metrics for task fulfillment, primary-role retention, energy, and allocation score.
- Mission outcome monitoring reconciles dispatch records with every observed flight state (outbound, returning, completed, aborted, or rejected), and reports delivered quantities, energy expenditure, and success rates by dynamic group.
- Resource mission orchestration binds each allocated task to the nearest seasonally available compatible resource patch, tries alternate sources when route or energy checks reject a candidate, and launches the assigned drone through the tick-based flight engine.
- Dispatch outcomes distinguish launched and rejected tasks; failed dispatches release the drone assignment, while successful missions deposit collected resources only after returning to the hive.
- Flight launch accepts a drone already assigned by DBRAA only when its assigned role matches the resource mission, closing the allocation-to-flight handoff.
- Wax is excluded from environmental collection planning because it is produced inside the hive.
- CLI scenario demonstrates task allocation, resource trips, continuous flight ticks, return delivery, and rest.
- Wax is explicitly not treated as a field resource; it is produced in the hive.
- Automated tests for lifecycle, allocation, groups, inventory, demand-driven work planning, safety gating, swarm metrics, resource-source selection, mission dispatch, alternate-source fallback, return delivery, safe resource trips, collision trajectories, communication latency/loss, telemetry freshness, and emergency return.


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
Next: add a mission outcome monitor that reconciles completed, aborted, and returning flights with task status, then measure delivered-resource productivity by group and implement lifecycle population dynamics and a simulation event journal. No physical-drone integration or merge to `main` is included.

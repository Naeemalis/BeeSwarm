# BeeSwarm — System Architecture

## 1. Architectural style
A modular Java simulation core with centralized decision-making and hierarchical execution groups. Domain logic is independent from presentation. Typed domain objects are used between modules; a full event journal is planned for the scenario engine.

## 2. Technology baseline
- Java 21 toolchain, Gradle, and JUnit 5.
- No GUI framework in the core; visualization is a later adapter.

## 3. Logical modules
1. Colony & Hive Management — colony identity, hive capacity, inventory, and health.
2. Drone Registry — stable identity, operational state, energy, capabilities, and location.
3. Lifecycle Engine (BLSE) — development stages, adult emergence, age, maturity, and flexible transitions.
4. Role & Allocation Engine (DBRAA) — primary/alternative roles, eligibility, suitability scoring, and assignment.
5. Dynamic Group Manager — task groups with hierarchical leaders.
6. Geospatial & Environment Engine — terrain, flower fields, water sources, weather, routes, and hive suitability.
7. Resource Engine — nectar, pollen, water collection; wax production/use; storage and consumption.
8. Communication Engine — message routing, delays, packet loss, and central-link availability.
9. Constraint Management Engine (CME) — detection, impact assessment, mitigation, recovery, and history.
10. Scenario & Metrics Engine — deterministic execution, event history, and performance measures.

## 4. Current code structure

```text
src/main/java/com/naeemsoft/beeswarm/
  allocation/   DBRAA weights and allocator
  colony/       Colony aggregate
  domain/       Drone, roles, lifecycle stage, task demand, assignment
  geography/    GeoPoint, ResourceSource, TerrainCell, and TerrainMap
  groups/       SwarmGroup and DynamicGroupManager
  hive/         Hive model
  lifecycle/    Biological lifecycle rules and engine
  resources/    ResourceType and ResourceInventory
  simulation/   ResourcePatch, SimulationConfig, WeatherState, PathPlanner, FlightSimulationEngine, CentralCommunicationBus, CentralSwarmCoordinator, ColonyWorkPlanner, SwarmWorkCycle, ResourceMissionOrchestrator, MissionDispatch, SwarmPerformanceMetrics
  BeeSwarmApplication.java
src/test/java/com/naeemsoft/beeswarm/
  allocation/   hybrid allocation tests
  groups/       dynamic group and leader tests
  lifecycle/    lifecycle readiness tests
  resources/    inventory tests
  simulation/   resource trip and return-safety tests
```

## 5. Simulation flow
Scenario state -> colony demand -> lifecycle/readiness update -> central role allocation -> dynamic hierarchical groups -> resource-trip dispatch -> distance and energy checks -> source harvest -> simulated return -> hive inventory delivery -> metrics/event history.

## 6. DBRAA baseline
The initial weighted score uses demand (0.25), capability (0.20), maturity (0.15), energy (0.15), experience (0.10), and safety suitability (0.15). These are engineering starting values, not empirically validated biological constants; keep them configurable and evaluate them through scenarios.

Hard gates take precedence: mature adult, available, role capability, minimum energy reserve, and safety-readiness threshold. One drone cannot receive multiple tasks in one allocation pass. Ties use stable drone ID.

## 7. Dynamic groups
The central allocator supplies current task assignments. The group manager groups assigned drones by role and selects a leader deterministically using safety readiness, energy, and experience. Membership is rebuilt from each allocation cycle.

## 8. Resource trip model
- Environmental patches contain finite nectar, pollen, or water, with a configurable seasonal accessibility factor for spring, summer, autumn, and winter.
- Wax is synthesized by adult workers in the hive and is not harvested from an environmental patch.
- Trip distance is the round trip from hive to source and back.
- Energy cost is distance multiplied by the configured energy-per-distance coefficient.
- A trip is rejected if the drone would fall below the configured return-energy reserve.
- Source stock is reduced and hive stock credited only after the simulated return is accepted.
- Quantities are abstract scenario units; calibration against biological/engineering measurements remains future work.

## 9. Terrain, routing, and weather model
- Terrain is represented as a sparse eight-connected grid with elevation and blocked cells.
- A deterministic A* planner searches around blocked terrain and avoids diagonal corner-cutting.
- Unspecified grid cells are treated as traversable at zero elevation; scenario authors must define known obstacles and elevations.
- Route distance includes waypoint elevation changes. A route is rejected when the start or destination is blocked or no path is found.
- Weather includes wind vector, precipitation, and visibility. Wind energy cost is averaged across outbound and return directions; rain and low visibility add conservative energy overhead.
- Seasonal availability factors are scenario inputs, not universal biological constants; they can represent local flowering calendars and water-source seasonality.
- These weather coefficients are engineering assumptions for scenario comparison, not validated aerodynamic or biological measurements.
- The current model does not yet simulate continuous movement, flight time, gust dynamics, temperature, or weather changes during a trip.

## 10. Tick-based flight movement
- `FlightSimulationEngine` advances active missions in discrete global ticks using a configured maximum travel distance per tick.
- Each mission tracks its drone, current position, route waypoint, outbound/return state, distance, energy expenditure, and delivered cargo.
- Launch is rejected unless the drone is a mature available adult with the required capability and enough energy for a conservative round-trip reserve.
- Energy is consumed incrementally as the drone moves; cargo is harvested at the source and deposited in the hive inventory only after return.
- Collision arbitration is deterministic by drone ID: a later proposed position yields when it conflicts with an already accepted position. This is a simplified separation model, not full 3D collision physics.
- Idle available adult drones can execute a rest/recovery step; energy is capped at 100.
- The current movement model is waypoint-based and does not yet model acceleration, inertia, rotor dynamics, wind drift, altitude clearance envelopes, or dynamic obstacle updates.

## 11. Central communication and dispatch
- `CentralCommunicationBus` models typed messages, tick latency, seeded packet loss, and central-link availability.
- `CentralSwarmCoordinator` accepts only delivered telemetry and rejects stale reports for dispatch decisions.
- New central dispatch is blocked during a central-link outage. The current outage model does not yet provide a fully autonomous decentralized control mode.

## 12. Demand-driven colony work cycle
- `ColonyWorkPlanner` compares nectar, pollen, and water inventory against configurable colony stock targets.
- Each planned collection trip becomes a prioritized `TaskDemand`; the trip count is bounded by scenario configuration.
- Unsafe resource conditions are represented by per-resource safety levels and are rejected by DBRAA hard eligibility gates.
- Wax is deliberately excluded from field collection demand because it is produced within the hive.
- `SwarmWorkCycle` runs planning, central DBRAA allocation, dynamic hierarchical group formation, and performance calculation as one repeatable unit.
- `SwarmPerformanceMetrics` reports planned/assigned tasks, eligible/assigned drones, fulfillment ratio, primary-role retention, average assigned energy, average allocation score, group count, and assignments by role.
- These metrics describe allocation outcomes; actual delivered resource productivity is not yet measured by this work-cycle layer.

## 13. Resource mission orchestration
- `ResourceMissionOrchestrator` takes the output of the central work cycle and binds each allocated collection task to an environmental patch of the matching resource type.
- Candidate patches are filtered by seasonal availability and ranked by hive-to-source distance, with stable source-ID tie-breaking.
- The orchestrator tries the next candidate if a nearer patch is rejected by route or energy validation.
- A drone assigned by DBRAA may enter the flight engine only when its current assigned role matches the source resource role. The flight engine does not double-assign that drone.
- If no source can be launched, the assignment is released and a rejected `MissionDispatch` records the reason. Successful launches are retained in the result for monitoring.
- The existing flight engine remains authoritative for path planning, energy consumption, collision yielding, harvesting, return, and inventory delivery. Source depletion and hive deposit are not performed by the orchestrator.

## 14. Mission outcome monitoring and productivity
- `MissionOutcomeMonitor` registers each task dispatch against its launched `FlightMission`, preserving the task and dynamic-group relationship.
- Call `observe(flightEngine)` after each simulation tick to refresh task-level state and produce an immutable colony-wide report.
- A mission contributes delivered-resource productivity only after `FlightStatus.COMPLETED`; collected cargo on an aborted return is not counted as delivered.
- Group metrics include launched mission count, completed and aborted missions, rejected dispatches, success rate, delivered quantity by resource, and energy spent.
- Dispatch rejection is retained as a task outcome and attributed to the assigned group when group membership is known.

## 14. Known limitations and next work
Mission launch is now connected to allocation, but there is not yet a persistent mission outcome monitor that updates task state across later ticks, handles retries after aborts, or measures delivered-resource productivity by group. A full event journal, dynamic population birth/development, hive consumption and wax-production accounting, and dynamic weather/hazard updates remain future work. Flight remains a simplified waypoint-based simulation rather than validated physical flight dynamics. Visualization follows core validation; physical-drone integration requires a separate safety review.

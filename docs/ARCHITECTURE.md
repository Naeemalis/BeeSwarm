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
  geography/    GeoPoint and ResourceSource
  groups/       SwarmGroup and DynamicGroupManager
  hive/         Hive model
  lifecycle/    Biological lifecycle rules and engine
  resources/    ResourceType and ResourceInventory
  simulation/   ResourcePatch, SimulationConfig, TripResult, ResourceCollectionEngine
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
- Environmental patches contain finite nectar, pollen, or water.
- Wax is synthesized by adult workers in the hive and is not harvested from an environmental patch.
- Trip distance is the round trip from hive to source and back.
- Energy cost is distance multiplied by the configured energy-per-distance coefficient.
- A trip is rejected if the drone would fall below the configured return-energy reserve.
- Source stock is reduced and hive stock credited only after the simulated return is accepted.
- Quantities are abstract scenario units; calibration against biological/engineering measurements remains future work.

## 9. Safety and failure behavior
If central connectivity is lost, drones do not accept new central tasks. Unsafe tasks are paused, hazards avoided, and safe return/reconnection follows scenario settings. This preserves centralized control while providing local safe behavior.

## 10. Known limitations and next work
The current trip engine models direct-line travel only. It does not yet model terrain obstruction, wind, weather, drone coordinates changing over time, collision avoidance, rest cycles, or communication loss. These are explicit next-stage features, not assumed to be implemented.

Next: terrain-aware path planning, environment/hazard effects, simulation clock and event journal, energy recovery, and scenario metrics. Visualization follows core validation. Physical-drone integration requires a separate safety review.

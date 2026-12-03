# BeeSwarm — System Architecture

## 1. Architectural style
A modular Java simulation core with centralized decision-making and hierarchical execution groups. Domain logic is independent of presentation. Modules exchange typed domain objects; simulation events will be introduced with the scenario engine.

## 2. Technology baseline
- Java 21 toolchain.
- Gradle build and dependency management.
- JUnit 5 automated tests.
- No GUI framework in the core; visualization is a later adapter.

## 3. Logical modules
1. **Colony & Hive Management** — colony identity, hive capacity, inventory, and health.
2. **Drone Registry** — stable identity, operational state, energy, capabilities, and location.
3. **Lifecycle Engine (BLSE)** — egg, larva, pupa, adult emergence, adult age, maturity, and flexible transitions.
4. **Role & Allocation Engine (DBRAA)** — primary/alternative roles, eligibility, suitability scoring, and assignment.
5. **Dynamic Group Manager** — role/task-oriented groups with deterministic hierarchical leader selection.
6. **Geospatial & Environment Engine** — terrain, flower fields, water sources, weather, routes, and hive suitability.
7. **Resource Engine** — nectar, pollen, water, wax production/use, storage, and consumption.
8. **Communication Engine** — message routing, delays, packet loss, and central-link availability.
9. **Constraint Management Engine (CME)** — detection, impact assessment, mitigation, recovery, and history.
10. **Scenario & Metrics Engine** — deterministic execution, event history, and performance measures.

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
  BeeSwarmApplication.java
src/test/java/com/naeemsoft/beeswarm/
  allocation/   hybrid allocation tests
  groups/       dynamic group and leader tests
  lifecycle/    lifecycle readiness tests
  resources/    non-negative inventory tests
```

## 5. Control flow
Scenario state -> colony resource needs -> lifecycle/readiness update -> candidate eligibility -> suitability scoring -> central allocation -> hierarchical group formation -> resource/mission execution -> constraint monitoring -> metrics and history.

## 6. DBRAA baseline
The initial weighted score uses demand (0.25), capability (0.20), maturity (0.15), energy (0.15), experience (0.10), and safety suitability (0.15). A small primary-role stability preference is applied after the weighted score. These are engineering starting values, not empirically validated biological constants; they must remain configurable and be evaluated through scenarios.

Hard gates take precedence over score: a drone must be a mature adult, available, capable of the requested role, have at least the minimum energy reserve, and meet the safety-readiness threshold. One drone cannot receive multiple tasks in the same allocation pass. Candidate ties are resolved by stable drone ID.

## 7. Group formation
The central allocator supplies the current task assignments. The Dynamic Group Manager groups assigned drones by operational role. Within each group, leadership is selected deterministically using safety readiness, energy, and experience; drone ID breaks ties. Group membership is rebuilt from the current allocation, so group composition is dynamic rather than permanent.

## 8. Resource and geography invariants
- Resource inventory quantities are finite and never negative.
- A failed consumption request leaves inventory unchanged.
- Resource sources are separate from hive inventory.
- A source-to-hive transfer must only credit hive inventory after a simulated successful return and delivery; this transfer workflow is not yet implemented.
- Coordinates use scenario-defined Cartesian units; real map coordinates and terrain routing are future work.

## 9. Failure behavior
If central connectivity is lost, drones follow preconfigured safe behavior: do not accept new centrally coordinated tasks, pause tasks that have become unsafe, avoid hazardous areas, and attempt safe return or reconnection according to scenario settings. This preserves centralized control while avoiding unsafe dependence on a live link.

## 10. Implementation sequence
- Phase 1: requirements, Java project, domain model, lifecycle baseline, DBRAA baseline, tests.
- Phase 2 foundation: colony/hive models, dynamic groups, resource inventory, coordinate and resource-source models, unit tests.
- Next phase: connect these models in a deterministic simulation step; implement resource gathering/return, terrain and environmental conditions, communication, constraint scenarios, metrics, and finally visualization.
- Optional hardware integration design is considered only after simulation validation and a separate safety review.

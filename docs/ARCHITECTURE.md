# BeeSwarm — System Architecture

## 1. Architectural style
A modular Java simulation core with centralized decision-making and hierarchical execution groups. Domain logic is independent of presentation. Modules exchange typed domain objects and, as the engine grows, explicit simulation events.

## 2. Technology baseline
- Java 21 LTS toolchain.
- Gradle build and dependency management.
- JUnit 5 for automated tests.
- No GUI framework in the core; visualization is a later adapter.

## 3. Logical modules
1. **Colony & Hive Management** — colony state, hive capacity, inventory, and health.
2. **Drone Registry** — identity, operational state, energy, capabilities, and location.
3. **Lifecycle Engine (BLSE)** — egg, larva, pupa, adult emergence, adult age, maturity, and flexible transitions.
4. **Role & Allocation Engine (DBRAA)** — primary/alternative roles, eligibility, suitability scoring, and assignment.
5. **Dynamic Group Manager** — task-oriented groups with hierarchical leaders.
6. **Geospatial & Environment Engine** — terrain, flower fields, water sources, weather, routes, and hive suitability.
7. **Resource Engine** — nectar, pollen, water, wax production/use, storage, and consumption.
8. **Communication Engine** — message routing, delays, packet loss, and central-link availability.
9. **Constraint Management Engine (CME)** — detection, impact assessment, mitigation, recovery, and history.
10. **Scenario & Metrics Engine** — scenario setup, deterministic execution, event history, and performance measures.

## 4. Current code structure

```text
src/main/java/com/naeemsoft/beeswarm/
  domain/       Drone, roles, lifecycle stage, task demand, assignment
  lifecycle/    Biological lifecycle rules and engine
  allocation/   DBRAA weights and allocator
  BeeSwarmApplication.java
src/test/java/com/naeemsoft/beeswarm/
  lifecycle/    lifecycle tests
  allocation/   hybrid allocation tests
```

## 5. Control flow
Environment and colony state -> demand calculation -> lifecycle/readiness update -> candidate eligibility -> suitability scoring -> central allocation -> hierarchical group formation -> task execution -> constraint monitoring -> metrics and history.

## 6. DBRAA baseline
The initial weighted score uses demand (0.25), capability (0.20), maturity (0.15), energy (0.15), experience (0.10), and safety suitability (0.15). A small primary-role stability preference is applied after the weighted score. Weights are engineering starting values, not empirically validated biological constants; they must remain configurable and be evaluated through scenarios.

Hard gates take precedence over score: drone must be a mature adult, available, capable of the requested role, have at least the minimum energy reserve, and meet the safety-readiness threshold. One drone cannot receive multiple tasks in the same allocation pass. Candidate ties are resolved by stable drone ID.

## 7. Failure behavior
If central connectivity is lost, drones follow preconfigured safe behavior: do not accept new centrally coordinated tasks, pause tasks that have become unsafe, avoid hazardous areas, and attempt safe return or reconnection according to scenario settings. This preserves centralized control while avoiding unsafe dependence on a live link.

## 8. Implementation sequence
- Phase 1: requirements, Java project, domain model, lifecycle baseline, DBRAA baseline, tests.
- Phase 2: resources, hive/colony state, task execution, event history, and constraint scenarios.
- Phase 3: geography, routes, communication simulation, dynamic groups, and multi-hive behavior.
- Phase 4: reproducible scenario runner, metrics, and visualization/dashboard.
- Phase 5: optional hardware integration design, only after simulation validation.

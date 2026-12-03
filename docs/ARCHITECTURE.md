# BeeSwarm — System Architecture

## 1. Architectural style
A modular simulation core with centralized decision-making and hierarchical execution groups. Modules exchange typed domain events and state snapshots; visualization stays outside the domain engine.

## 2. Logical modules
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

## 3. Control flow
Environment and colony state -> demand calculation -> lifecycle/readiness update -> candidate eligibility -> suitability scoring -> central allocation -> hierarchical group formation -> task execution -> constraint monitoring -> metrics and history.

## 4. Failure behavior
If central connectivity is lost, drones follow preconfigured safe behavior: do not accept new centrally coordinated tasks, pause tasks that have become unsafe, avoid hazardous areas, and attempt safe return or reconnection according to scenario settings. This preserves centralized control while avoiding unsafe dependence on a live link.

## 5. Data ownership
Each module owns its state and exposes explicit operations. Lifecycle owns age and development state; role allocation owns eligibility and assignment decisions; resource engine owns inventory; constraint engine owns constraint events and mitigation state.

## 6. Implementation sequence
- Phase 1: requirements, domain model, data model, deterministic simulation core.
- Phase 2: lifecycle, hybrid allocation, resources, and constraint scenarios.
- Phase 3: geography, routes, communication simulation, and multi-hive behavior.
- Phase 4: visualization/dashboard and comparative experiments.
- Phase 5: optional hardware integration design, only after simulation validation.

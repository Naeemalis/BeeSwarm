# BeeSwarm — Software Requirements Specification

## 1. Purpose
Define a Java software simulation for a honeybee-inspired drone colony. A simulated bee is represented by one drone entity; there is no separate bee agent.

## 2. Scope
The system models virtual colonies and hives, drones, biological lifecycle, task allocation, resource sites, environmental conditions, communication events, constraints, and safe recovery. The initial release does not control physical aircraft.

## 3. Approved operating model

| Concern | Decision |
|---|---|
| Initial mode | Software simulation |
| Implementation language | Java |
| Command and coordination | Centralized |
| Group leadership | Hierarchical |
| Group formation | Dynamic |
| Work roles | Hybrid: primary role plus qualified alternatives |
| Lifecycle | Flexible biological lifecycle and adult age model |

## 4. Functional requirements
- **FR-01 Colony and hive:** represent colonies and one or more hives, including capacity, inventory, and condition.
- **FR-02 Drone identity:** stable unique identity independent of lifecycle stage, role, group, or assignment.
- **FR-03 Lifecycle:** represent egg, larva, pupa, and adult stages. Only mature, operational adults may receive operational flight or collection tasks. Adult worker age stages remain flexible rather than rigid task restrictions.
- **FR-04 Capabilities and roles:** each drone has capabilities and one primary role. Alternative roles require eligibility, capability, energy, and safety checks.
- **FR-05 Work allocation:** central allocator evaluates demand, scores candidates, preserves primary roles when practical, and prevents conflicting assignments.
- **FR-05a Colony stock planning:** convert nectar, pollen, and water deficits against configurable stock targets into bounded, prioritized collection-trip demands.
- **FR-05b Safety-aware allocation:** unsafe resource conditions must prevent dispatch for the affected task type.
- **FR-05c Work-cycle metrics:** report planned and assigned tasks, fulfillment, role retention, energy, allocation score, and dynamic group formation.
- **FR-05d Mission orchestration:** bind allocated collection tasks to seasonally available compatible resource patches, rank candidate sources deterministically, and launch missions through the flight engine.
- **FR-05e Dispatch fallback:** try alternate compatible sources after route/energy rejection and release assignments when no candidate can launch.
- **FR-05f Mission accounting:** preserve the flight engine as the authority for source harvesting and hive inventory delivery; only completed return missions may deposit resources.
- **FR-06 Dynamic groups:** form and reorganize task groups based on task, location, availability, and leadership requirements.
- **FR-07 Resources:** represent nectar, pollen, water, and wax, including source availability, quality, depletion, storage, and use.
- **FR-08 Geography and environment:** represent virtual terrain, obstacles, weather, water sources, flower fields, and hive locations.
- **FR-09 Communication:** represent messages, delay, loss, link availability, and central-link failure.
- **FR-10 Constraints and safety:** detect biological, environmental, resource, technical, communication, operational, and colony-level constraints. Responses prioritize pause, avoidance, safe return, reassignment, and recovery.
- **FR-11 Observability:** record assignments, lifecycle transitions, resource changes, constraint events, and task outcomes, including decision rationale.
- **FR-12 Reproducibility:** support configurable random seeds for repeatable scenarios.

## 5. Non-functional requirements
- Deterministic behavior for identical inputs and random seed.
- Modular components with explicit interfaces.
- Unit tests for lifecycle, eligibility, allocation, constraints, and resource accounting.
- No mandatory cloud service or physical hardware in the initial simulation.
- Configuration separated from algorithms.
- Clear logs and documented assumptions.

## 6. Safety boundaries
Threat handling is limited to detection, alerting, risk assessment, avoidance, safe return, isolation of contaminated resources, and recovery. No offensive targeting or attacks.

## 7. Implemented foundation (initial code baseline)
- Java 21 Gradle project structure and JUnit 5 test configuration.
- Drone, lifecycle stage, operational status, role, task demand, and assignment models.
- Configurable lifecycle timing and a first lifecycle progression engine.
- DBRAA baseline scoring weights and central hybrid-role allocation.
- Command-line allocation example and initial automated tests.

## 8. Implemented demand-driven work-cycle foundation
- Colony stock targets are compared with current nectar, pollen, and water inventory.
- Resource deficits generate a bounded number of role-specific trip demands.
- Wax is not treated as an environmental collection resource.
- Per-resource safety levels flow into DBRAA eligibility checks.
- Allocated drones are grouped by role with deterministic hierarchical leaders.
- Each work cycle returns immutable assignments, groups, and operational performance metrics.

## 9. Implemented mission-orchestration foundation
- Every allocated collection task is matched only with a source of its required resource type.
- Seasonal source availability is checked before launch.
- Candidate sources are ranked by distance with deterministic tie-breaking.
- A rejected source does not prevent trying another viable source.
- A failed dispatch releases the drone's assignment and records a reason.
- A successful dispatch uses the DBRAA-assigned role and delegates flight safety, harvesting, return, and inventory delivery to the flight engine.

## 10. Mission outcome and productivity requirements
- **FR-13 Mission reconciliation:** associate each dispatched task with its flight mission and dynamic group.
- **FR-14 Mission-state monitoring:** report outbound, returning, completed, aborted, and rejected dispatch outcomes after each observed tick.
- **FR-15 Delivery accounting:** count resource as delivered only after a completed return to the hive; aborted cargo is excluded from delivered productivity.
- **FR-16 Group productivity:** calculate completed/aborted/rejected mission counts, success rate, delivered quantity by resource, and energy expenditure for each group.

## 10. Initial acceptance criteria
1. Create a colony, hive, and configurable drone population.
2. Advance lifecycle time and verify development transitions.
3. Prevent immature or unavailable drones from receiving operational assignments.
4. Allocate tasks using the hybrid role model.
5. Reassign qualified drones when demand changes.
6. Reject unsafe or infeasible tasks.
7. Record why a task was assigned or rejected.
8. Run repeatable scenarios and automated tests.

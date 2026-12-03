# BeeSwarm — Constraints and Safety Model

## 1. Constraint categories
- Biological: lifecycle readiness, health, age-related capability, colony workforce imbalance.
- Geographic/environmental: distance, terrain, obstacles, weather, drought, habitat changes.
- Resource: scarcity, quality, depletion, contamination, competition between hives.
- Technical: battery, payload, motor/sensor faults, navigation uncertainty, compute limits.
- Communication: latency, packet loss, interference, disconnected central command.
- Operational: conflicting tasks, poor allocation, group size, leader unavailability.
- Safety/threat: predators, disease indicators, chemical contamination, storms, collision hazards.
- Legal/ethical: privacy, protected habitats, airspace rules, environmental impact for any future physical deployment.

## 2. Constraint lifecycle
Observe -> detect -> classify -> estimate severity and confidence -> identify affected entities and dependent tasks -> choose mitigation -> verify recovery -> record outcome.

## 3. Safety invariants
- A drone below its configured return-energy reserve cannot start a task whose return is infeasible.
- Immature, disabled, or faulted drones cannot receive operational assignments.
- Uncertain or hazardous resource sources can be quarantined from collection.
- Unsafe tasks are paused; safe alternatives may be selected.
- Loss of central connectivity does not trigger offensive behavior. It triggers safe hold, hazard avoidance, reconnection, or safe return.
- The system records the reason for every rejected or interrupted assignment.

## 4. Initial severity model
Use a configurable 0–100 risk score based on probability, severity, exposure duration, affected scope, and recovery difficulty. Initial weights are provisional and must be calibrated through simulation experiments; they are not biological measurements.

## 5. Required test scenarios
1. Sudden water scarcity.
2. Flower-field depletion during collection.
3. Storm while groups are away from the hive.
4. Battery reserve breach.
5. Sensor fault and uncertain location.
6. Central communication outage.
7. Contaminated water/flower source.
8. Loss of a group leader.
9. Simultaneous biological and technical incidents.
10. Multiple hives competing for a limited resource.

## 6. Metrics
Detection delay, false-positive rate, missed-event rate, unsafe task starts, successful safe returns, recovery time, resource loss, task completion, and colony service coverage.

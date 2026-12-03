package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.resources.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DynamicRecoveryEngineTest {
    private Drone forager(String id, double energy) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1.0, energy,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 5, 0.95);
    }

    private FlightSimulationEngine engine() {
        return new FlightSimulationEngine(SimulationConfig.defaults(),
                new TerrainMap(1.0), WeatherState.calm(), Season.SPRING, 2.0, 0.25);
    }

    private MissionOutcomeReport abortedOutcome() {
        MissionOutcome failed = new MissionOutcome("task-nectar-1", "DR-FAILED", "GROUP-FORAGING",
                "PATCH-OLD", ResourceType.NECTAR, MissionOutcomeStatus.ABORTED,
                "Energy depleted", 1, 3, 0, 0, 2, 2);
        return new MissionOutcomeReport(3, List.of(failed), java.util.Map.of(),
                0, 1, 0, 0, 2);
    }

    @Test
    void retriesWithDifferentEligibleDroneAndKeepsOriginalFailure() {
        Drone failed = forager("DR-FAILED", 5);
        Drone replacement = forager("DR-REPLACEMENT", 90);
        ResourcePatch source = new ResourcePatch("PATCH-NEW", ResourceType.NECTAR,
                new GeoPoint(4, 0, 0), 20);
        FlightSimulationEngine flight = engine();
        DynamicRecoveryEngine recovery = new DynamicRecoveryEngine(2);

        RecoveryReport report = recovery.recover(abortedOutcome(),
                List.of(failed, replacement), List.of(source), new GeoPoint(0, 0, 0),
                Season.SPRING, flight, new ResourceInventory());

        assertEquals(1, report.attempts().size());
        RecoveryAttempt attempt = report.attempts().get(0);
        assertEquals("DR-FAILED", attempt.failedDroneId());
        assertEquals("DR-REPLACEMENT", attempt.replacementDroneId());
        assertEquals(RecoveryAttemptStatus.LAUNCHED, attempt.status());
        assertEquals(1, report.activeRecoveryMissions());
        assertEquals(1, flight.missions().size());
    }

    @Test
    void doesNotLaunchDuplicateWhileReplacementMissionIsActive() {
        Drone replacement = forager("DR-REPLACEMENT", 90);
        FlightSimulationEngine flight = engine();
        DynamicRecoveryEngine recovery = new DynamicRecoveryEngine(2);
        ResourceInventory inventory = new ResourceInventory();
        List<ResourcePatch> sources = List.of(new ResourcePatch("PATCH-NEW",
                ResourceType.NECTAR, new GeoPoint(4, 0, 0), 20));

        recovery.recover(abortedOutcome(), List.of(replacement), sources,
                new GeoPoint(0, 0, 0), Season.SPRING, flight, inventory);
        RecoveryReport second = recovery.recover(abortedOutcome(), List.of(replacement), sources,
                new GeoPoint(0, 0, 0), Season.SPRING, flight, inventory);

        assertEquals(1, flight.missions().size());
        assertEquals(1, second.attempts().size());
        assertEquals(1, second.activeRecoveryMissions());
    }

    @Test
    void enforcesRetryLimitAndDoesNotReuseFailedDrone() {
        Drone failed = forager("DR-FAILED", 90);
        FlightSimulationEngine flight = engine();
        DynamicRecoveryEngine recovery = new DynamicRecoveryEngine(0);

        RecoveryReport report = recovery.recover(abortedOutcome(), List.of(failed), List.of(
                new ResourcePatch("PATCH-NEW", ResourceType.NECTAR,
                        new GeoPoint(4, 0, 0), 20)), new GeoPoint(0, 0, 0),
                Season.SPRING, flight, new ResourceInventory());

        assertTrue(report.attempts().isEmpty());
        assertEquals(0, flight.missions().size());
        assertEquals(1, report.exhaustedTasks());
    }

    @Test
    void doesNotRecoverWhenNoEligibleReplacementExists() {
        Drone incapable = new Drone("DR-OTHER", LifecycleStage.ADULT, 25, 1.0, 90,
                OperationalStatus.AVAILABLE, DroneRole.POLLEN_COLLECTION,
                EnumSet.of(DroneRole.POLLEN_COLLECTION), 5, 0.95);
        DynamicRecoveryEngine recovery = new DynamicRecoveryEngine(2);

        RecoveryReport report = recovery.recover(abortedOutcome(), List.of(incapable), List.of(
                new ResourcePatch("PATCH-NEW", ResourceType.NECTAR,
                        new GeoPoint(4, 0, 0), 20)), new GeoPoint(0, 0, 0),
                Season.SPRING, engine(), new ResourceInventory());

        assertTrue(report.attempts().isEmpty());
        assertEquals(0, report.activeRecoveryMissions());
    }
}

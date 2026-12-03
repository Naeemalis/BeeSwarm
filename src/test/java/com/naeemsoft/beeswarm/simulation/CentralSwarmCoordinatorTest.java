package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import com.naeemsoft.beeswarm.resources.*;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CentralSwarmCoordinatorTest {
    private Drone drone(String id, double energy) {
        return new Drone(id, LifecycleStage.ADULT, 25, 1.0, energy,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 4, 0.95);
    }

    @Test
    void communicationHonorsLatencyAndDeliversInDeterministicOrder() {
        CentralCommunicationBus bus = new CentralCommunicationBus(2, 1.0, 17);
        CommunicationMessage message = bus.send("DR-1", "CENTRAL",
                CommunicationType.HEARTBEAT, "ready");
        assertNotNull(message);
        assertTrue(bus.advanceTick().isEmpty());
        List<CommunicationMessage> delivered = bus.advanceTick();
        assertEquals(1, delivered.size());
        assertEquals(message.messageId(), delivered.get(0).messageId());
        assertEquals(0, bus.pendingCount());
    }

    @Test
    void centralLinkLossBlocksCentralMessagesAndDispatch() {
        CentralCommunicationBus bus = new CentralCommunicationBus(0, 1.0, 2);
        CentralSwarmCoordinator coordinator = new CentralSwarmCoordinator(bus);
        bus.setCentralLinkAvailable(false);

        assertNull(coordinator.reportTelemetry(drone("DR-OFFLINE", 90),
                new GeoPoint(0, 0, 0), 0));
        assertFalse(coordinator.canDispatch());
        assertTrue(coordinator.selectDrone(List.of(drone("DR-OFFLINE", 90)),
                Map.of("DR-OFFLINE", DroneRole.FORAGING),
                Map.of("DR-OFFLINE", new GeoPoint(0, 0, 0)),
                new GeoPoint(1, 0, 0), 20, 0, 2).isEmpty());
    }

    @Test
    void dispatchUsesOnlyFreshDeliveredTelemetryAndNearestReadyDrone() {
        CentralCommunicationBus bus = new CentralCommunicationBus(1, 1.0, 42);
        CentralSwarmCoordinator coordinator = new CentralSwarmCoordinator(bus);
        Drone near = drone("DR-NEAR", 80);
        Drone far = drone("DR-FAR", 95);

        coordinator.reportTelemetry(near, new GeoPoint(2, 0, 0), 0);
        coordinator.reportTelemetry(far, new GeoPoint(8, 0, 0), 0);
        coordinator.receive(bus.advanceTick());

        var selected = coordinator.selectDrone(List.of(far, near),
                Map.of("DR-NEAR", DroneRole.FORAGING, "DR-FAR", DroneRole.FORAGING),
                Map.of("DR-NEAR", new GeoPoint(2, 0, 0), "DR-FAR", new GeoPoint(8, 0, 0)),
                new GeoPoint(0, 0, 0), 20, 1, 2);
        assertTrue(selected.isPresent());
        assertEquals("DR-NEAR", selected.get().id());

        assertTrue(coordinator.selectDrone(List.of(near),
                Map.of("DR-NEAR", DroneRole.FORAGING),
                Map.of("DR-NEAR", new GeoPoint(2, 0, 0)),
                new GeoPoint(0, 0, 0), 20, 10, 2).isEmpty());
    }

    @Test
    void packetLossIsReproducibleAndDropsTelemetry() {
        CentralCommunicationBus bus = new CentralCommunicationBus(0, 0.0, 7);
        assertNull(bus.send("DR-LOSS", "CENTRAL", CommunicationType.HEARTBEAT, "x"));
        assertEquals(0, bus.pendingCount());
    }
}

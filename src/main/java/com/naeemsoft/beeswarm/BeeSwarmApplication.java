package com.naeemsoft.beeswarm;

import com.naeemsoft.beeswarm.allocation.DynamicBiologicalRoleAllocator;
import com.naeemsoft.beeswarm.domain.*;
import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceInventory;
import com.naeemsoft.beeswarm.resources.ResourceType;
import com.naeemsoft.beeswarm.simulation.*;
import java.util.EnumSet;
import java.util.List;

/** Command-line entry point for a deterministic allocation and resource-trip scenario. */
public final class BeeSwarmApplication {
    private BeeSwarmApplication() { }

    public static void main(String[] args) {
        Drone scout = new Drone("DR-001", LifecycleStage.ADULT, 25, 1.0, 92,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING, DroneRole.WATER_COLLECTION), 8, 0.95);
        Drone waterCollector = new Drone("DR-002", LifecycleStage.ADULT, 30, 1.0, 78,
                OperationalStatus.AVAILABLE, DroneRole.WATER_COLLECTION,
                EnumSet.of(DroneRole.WATER_COLLECTION, DroneRole.FORAGING), 5, 0.90);
        Drone immature = new Drone("DR-003", LifecycleStage.PUPA, 18, 0.0, 100,
                OperationalStatus.UNAVAILABLE, DroneRole.HIVE_MAINTENANCE,
                EnumSet.of(DroneRole.HIVE_MAINTENANCE), 0, 1.0);

        var allocation = new DynamicBiologicalRoleAllocator().allocate(
                List.of(scout, waterCollector, immature),
                List.of(new TaskDemand("TASK-WATER-01", DroneRole.WATER_COLLECTION, 0.9, 0.8)));
        System.out.println("=== Central task allocation ===");
        allocation.forEach(a -> System.out.printf("%s -> %s (score %.2f)%n",
                a.droneId(), a.taskId(), a.score()));

        ResourceInventory inventory = new ResourceInventory();
        List<ResourcePatch> patches = List.of(
                new ResourcePatch("FLOWER-FIELD-01", ResourceType.NECTAR, new GeoPoint(10, 0, 0), 12),
                new ResourcePatch("WATER-SOURCE-01", ResourceType.WATER, new GeoPoint(8, 6, 0), 9));
        var trips = new ResourceCollectionEngine(SimulationConfig.defaults()).collect(
                new GeoPoint(0, 0, 0), List.of(scout, waterCollector), patches, inventory);

        System.out.println("=== Resource collection trips ===");
        trips.forEach(t -> System.out.printf("%s | %s | delivered %.2f | energy %.2f | %s%n",
                t.droneId(), t.resourceType(), t.quantityDelivered(), t.energySpent(),
                t.successful() ? "RETURNED" : t.reason()));
        System.out.println("=== Hive inventory ===");
        inventory.snapshot().forEach((type, quantity) -> System.out.printf("%s = %.2f%n", type, quantity));

        System.out.println("=== Tick-based drone flight simulation ===");
        Drone flightDrone = new Drone("DR-004", LifecycleStage.ADULT, 22, 1.0, 95,
                OperationalStatus.AVAILABLE, DroneRole.FORAGING,
                EnumSet.of(DroneRole.FORAGING), 3, 0.92);
        GeoPoint hive = new GeoPoint(0, 0, 0);
        ResourcePatch flightFlower = new ResourcePatch("FLOWER-FLIGHT-DEMO",
                ResourceType.NECTAR, new GeoPoint(12, 4, 0), 20);
        ResourceInventory flightInventory = new ResourceInventory();
        FlightSimulationEngine flightEngine = new FlightSimulationEngine(
                SimulationConfig.defaults(), new com.naeemsoft.beeswarm.geography.TerrainMap(1.0),
                WeatherState.calm(), Season.SPRING, 2.0, 0.75);
        FlightMission mission = flightEngine.launch(flightDrone, hive, flightFlower, flightInventory);
        while ((mission.status() == FlightStatus.OUTBOUND || mission.status() == FlightStatus.RETURNING)
                && flightEngine.tick() < 100) {
            FlightStepResult step = flightEngine.step(flightInventory);
            System.out.printf("Tick %d | position (%.1f, %.1f) | %s%n",
                    step.tick(), mission.position().x(), mission.position().y(), mission.status());
        }
        System.out.printf("Flight %s | distance %.2f | energy %.2f | delivered %.2f | %s%n",
                mission.drone().id(), mission.distanceTravelled(), mission.energySpent(),
                mission.deliveredQuantity(), mission.status());
        flightEngine.restAvailableDrones(List.of(flightDrone));
        System.out.printf("Drone after rest: energy %.2f | status %s%n",
                flightDrone.energy(), flightDrone.status());
    }
}

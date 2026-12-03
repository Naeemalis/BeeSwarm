package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainCell;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PathPlannerTest {
    @Test
    void routesAroundBlockedTerrainCell() {
        TerrainMap terrain = new TerrainMap(1.0);
        terrain.put(new TerrainCell(5, 0, 0, true));

        PlannedRoute route = new PathPlanner().plan(
                new GeoPoint(0, 0, 0), new GeoPoint(10, 0, 0),
                terrain, WeatherState.calm());

        assertNotNull(route);
        assertTrue(route.distance() > 10.0);
        assertTrue(route.waypoints().size() > 2);
        assertFalse(route.waypoints().stream().anyMatch(p ->
                Math.round(p.x()) == 5 && Math.round(p.y()) == 0));
    }

    @Test
    void headwindAndRainIncreaseEnergyMultiplier() {
        WeatherState calm = WeatherState.calm();
        WeatherState adverse = new WeatherState(-1.0, 0.0, 0.8, 4.0);

        assertEquals(1.0, calm.energyMultiplier(1, 0), 1e-9);
        assertTrue(adverse.energyMultiplier(1, 0) > calm.energyMultiplier(1, 0));
    }

    @Test
    void refusesRouteWhenDestinationIsBlocked() {
        TerrainMap terrain = new TerrainMap(1.0);
        terrain.put(new TerrainCell(10, 0, 0, true));

        assertNull(new PathPlanner().plan(new GeoPoint(0, 0, 0),
                new GeoPoint(10, 0, 0), terrain, WeatherState.calm()));
    }
}

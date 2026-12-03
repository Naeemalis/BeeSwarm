package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.resources.ResourceType;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SeasonalResourceProfileTest {
    @Test
    void seasonalFactorsLimitAccessibleHarvestWithoutCreatingStock() {
        SeasonalResourceProfile profile = new SeasonalResourceProfile(Map.of(
                Season.SPRING, 1.0,
                Season.SUMMER, 0.5,
                Season.AUTUMN, 0.25,
                Season.WINTER, 0.0));
        ResourcePatch patch = new ResourcePatch("SEASONAL-FLOWERS", ResourceType.NECTAR,
                new GeoPoint(2, 3, 0), 20, profile);

        assertEquals(0, patch.availableQuantity(Season.WINTER), 1e-9);
        assertEquals(5, patch.harvest(5, Season.AUTUMN), 1e-9);
        assertEquals(15, patch.quantity(), 1e-9);
        assertEquals(0, patch.harvest(5, Season.WINTER), 1e-9);
    }
}

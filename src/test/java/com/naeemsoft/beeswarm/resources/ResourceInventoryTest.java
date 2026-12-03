package com.naeemsoft.beeswarm.resources;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResourceInventoryTest {
    @Test
    void preventsNegativeStockAndAllowsExactConsumption() {
        ResourceInventory inventory = new ResourceInventory();
        inventory.deposit(ResourceType.WATER, 12);
        assertFalse(inventory.consume(ResourceType.WATER, 13));
        assertEquals(12, inventory.quantity(ResourceType.WATER));
        assertTrue(inventory.consume(ResourceType.WATER, 12));
        assertEquals(0, inventory.quantity(ResourceType.WATER));
    }
}

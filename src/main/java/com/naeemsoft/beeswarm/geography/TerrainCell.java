package com.naeemsoft.beeswarm.geography;

/** One square in the terrain grid. Coordinates are integer grid indices. */
public record TerrainCell(int x, int y, double elevation, boolean blocked) {
    public TerrainCell {
        if (!Double.isFinite(elevation)) {
            throw new IllegalArgumentException("Terrain elevation must be finite");
        }
    }
}

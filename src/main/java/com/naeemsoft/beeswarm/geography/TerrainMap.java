package com.naeemsoft.beeswarm.geography;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Sparse terrain grid. Unspecified cells are traversable at zero elevation. */
public final class TerrainMap {
    private final double cellSize;
    private final Map<Long, TerrainCell> cells = new HashMap<>();

    public TerrainMap(double cellSize) {
        if (!Double.isFinite(cellSize) || cellSize <= 0) {
            throw new IllegalArgumentException("Cell size must be positive and finite");
        }
        this.cellSize = cellSize;
    }

    public synchronized void put(TerrainCell cell) {
        Objects.requireNonNull(cell);
        cells.put(key(cell.x(), cell.y()), cell);
    }

    public synchronized void putAll(Collection<TerrainCell> terrainCells) {
        Objects.requireNonNull(terrainCells).forEach(this::put);
    }

    public synchronized TerrainCell cell(int x, int y) {
        return cells.get(key(x, y));
    }

    public synchronized boolean isBlocked(int x, int y) {
        TerrainCell cell = cell(x, y);
        return cell != null && cell.blocked();
    }

    public synchronized double elevationAt(int x, int y) {
        TerrainCell cell = cell(x, y);
        return cell == null ? 0.0 : cell.elevation();
    }

    public double cellSize() { return cellSize; }

    public synchronized boolean hasObstacles() {
        return cells.values().stream().anyMatch(TerrainCell::blocked);
    }

    public synchronized boolean hasTerrainData() {
        return !cells.isEmpty();
    }

    private static long key(int x, int y) {
        return ((long) x << 32) ^ (y & 0xffffffffL);
    }
}

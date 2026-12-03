package com.naeemsoft.beeswarm.simulation;

import com.naeemsoft.beeswarm.geography.GeoPoint;
import com.naeemsoft.beeswarm.geography.TerrainMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** Deterministic A* planner over an eight-connected terrain grid. */
public final class PathPlanner {
    private static final int[][] DIRECTIONS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    public PlannedRoute plan(GeoPoint start, GeoPoint destination,
                             TerrainMap terrain, WeatherState weather) {
        if (start == null || destination == null || terrain == null || weather == null) {
            throw new NullPointerException("Route inputs cannot be null");
        }
        if (!terrain.hasTerrainData()) {
            return route(List.of(start, destination), weather);
        }

        double cellSize = terrain.cellSize();
        int sx = (int) Math.round(start.x() / cellSize);
        int sy = (int) Math.round(start.y() / cellSize);
        int tx = (int) Math.round(destination.x() / cellSize);
        int ty = (int) Math.round(destination.y() / cellSize);
        if ((sx == tx && sy == ty) || terrain.isBlocked(sx, sy) || terrain.isBlocked(tx, ty)) {
            return (sx == tx && sy == ty) ? route(List.of(start, destination), weather) : null;
        }
        int margin = Math.max(20, Math.abs(tx - sx) + Math.abs(ty - sy) + 5);
        int minX = Math.min(sx, tx) - margin, maxX = Math.max(sx, tx) + margin;
        int minY = Math.min(sy, ty) - margin, maxY = Math.max(sy, ty) + margin;

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator
                .comparingDouble(Node::estimatedTotal)
                .thenComparingInt(Node::x).thenComparingInt(Node::y));
        Map<Long, Double> costs = new HashMap<>();
        Map<Long, Long> previous = new HashMap<>();
        long startKey = key(sx, sy), targetKey = key(tx, ty);
        costs.put(startKey, 0.0);
        open.add(new Node(sx, sy, heuristic(sx, sy, tx, ty)));

        boolean found = false;
        while (!open.isEmpty()) {
            Node current = open.poll();
            long currentKey = key(current.x(), current.y());
            double currentCost = costs.getOrDefault(currentKey, Double.POSITIVE_INFINITY);
            if (current.estimatedTotal() > currentCost + heuristic(current.x(), current.y(), tx, ty) + 1e-9) {
                continue;
            }
            if (currentKey == targetKey) {
                found = true;
                break;
            }
            for (int[] direction : DIRECTIONS) {
                int nx = current.x() + direction[0], ny = current.y() + direction[1];
                if (nx < minX || nx > maxX || ny < minY || ny > maxY
                        || terrain.isBlocked(nx, ny)) continue;
                // Do not cut diagonally through the corner of an obstacle.
                if (direction[0] != 0 && direction[1] != 0
                        && (terrain.isBlocked(current.x() + direction[0], current.y())
                        || terrain.isBlocked(current.x(), current.y() + direction[1]))) continue;
                double step = Math.hypot(direction[0], direction[1]) * cellSize;
                double rise = terrain.elevationAt(nx, ny) - terrain.elevationAt(current.x(), current.y());
                double nextCost = currentCost + Math.hypot(step, rise);
                long nextKey = key(nx, ny);
                if (nextCost + 1e-9 < costs.getOrDefault(nextKey, Double.POSITIVE_INFINITY)) {
                    costs.put(nextKey, nextCost);
                    previous.put(nextKey, currentKey);
                    open.add(new Node(nx, ny, nextCost + heuristic(nx, ny, tx, ty) * cellSize));
                }
            }
        }
        if (!found) return null;

        List<GeoPoint> points = new ArrayList<>();
        long cursor = targetKey;
        while (cursor != startKey) {
            int x = (int) (cursor >> 32), y = (int) cursor;
            points.add(new GeoPoint(x * cellSize, y * cellSize, terrain.elevationAt(x, y)));
            Long parent = previous.get(cursor);
            if (parent == null) return null;
            cursor = parent;
        }
        points.add(new GeoPoint(sx * cellSize, sy * cellSize, terrain.elevationAt(sx, sy)));
        java.util.Collections.reverse(points);
        points.set(0, start);
        points.set(points.size() - 1, destination);
        return route(points, weather);
    }

    private static PlannedRoute route(List<GeoPoint> points, WeatherState weather) {
        double distance = 0, weightedMultiplier = 0;
        for (int i = 1; i < points.size(); i++) {
            GeoPoint a = points.get(i - 1), b = points.get(i);
            double segment = a.distanceTo(b);
            distance += segment;
            double dx = b.x() - a.x(), dy = b.y() - a.y();
            double outbound = weather.energyMultiplier(dx, dy);
            double inbound = weather.energyMultiplier(-dx, -dy);
            weightedMultiplier += segment * ((outbound + inbound) / 2.0);
        }
        double multiplier = distance == 0 ? weather.energyMultiplier(0, 0)
                : Math.max(1, weightedMultiplier / distance);
        return new PlannedRoute(points, distance, multiplier);
    }

    private static double heuristic(int x, int y, int tx, int ty) {
        return Math.hypot(tx - x, ty - y);
    }

    private static long key(int x, int y) {
        return ((long) x << 32) ^ (y & 0xffffffffL);
    }

    private record Node(int x, int y, double estimatedTotal) { }
}

package padej.soup.base.util.spatial;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SpatialGrid3D<T> {
    private final float cellSize;
    private final Map<GridKey, List<GridEntry<T>>> grid;

    public SpatialGrid3D(float cellSize) {
        this.cellSize = cellSize;
        this.grid = new ConcurrentHashMap<>();
    }

    public void insert(T object, float x, float y, float z) {
        GridKey key = getGridKey(x, y, z);
        grid.computeIfAbsent(key, k -> new ArrayList<>())
            .add(new GridEntry<>(object, x, y, z));
    }

    public void update(T object, float oldX, float oldY, float oldZ,
                      float newX, float newY, float newZ) {
        GridKey oldKey = getGridKey(oldX, oldY, oldZ);
        GridKey newKey = getGridKey(newX, newY, newZ);

        if (oldKey.equals(newKey)) {
            List<GridEntry<T>> entries = grid.get(oldKey);
            if (entries != null) {
                for (GridEntry<T> entry : entries) {
                    if (entry.object.equals(object)) {
                        entry.x = newX;
                        entry.y = newY;
                        entry.z = newZ;
                        return;
                    }
                }
            }
        } else {
            remove(object, oldX, oldY, oldZ);
            insert(object, newX, newY, newZ);
        }
    }

    public void remove(T object, float x, float y, float z) {
        GridKey key = getGridKey(x, y, z);
        List<GridEntry<T>> entries = grid.get(key);
        if (entries != null) {
            entries.removeIf(entry -> entry.object.equals(object));
            if (entries.isEmpty()) {
                grid.remove(key);
            }
        }
    }

    public List<T> queryRadius(float x, float y, float z, float radius) {
        List<T> results = new ArrayList<>();
        float radiusSquared = radius * radius;

        int minCellX = (int) Math.floor((x - radius) / cellSize);
        int maxCellX = (int) Math.floor((x + radius) / cellSize);
        int minCellY = (int) Math.floor((y - radius) / cellSize);
        int maxCellY = (int) Math.floor((y + radius) / cellSize);
        int minCellZ = (int) Math.floor((z - radius) / cellSize);
        int maxCellZ = (int) Math.floor((z + radius) / cellSize);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                    GridKey key = new GridKey(cellX, cellY, cellZ);
                    List<GridEntry<T>> entries = grid.get(key);

                    if (entries != null) {
                        for (GridEntry<T> entry : entries) {
                            float dx = entry.x - x;
                            float dy = entry.y - y;
                            float dz = entry.z - z;
                            float distSquared = dx * dx + dy * dy + dz * dz;

                            if (distSquared <= radiusSquared) {
                                results.add(entry.object);
                            }
                        }
                    }
                }
            }
        }

        return results;
    }

    public List<GridEntry<T>> queryRadiusWithPositions(float x, float y, float z, float radius) {
        List<GridEntry<T>> results = new ArrayList<>();
        float radiusSquared = radius * radius;

        int minCellX = (int) Math.floor((x - radius) / cellSize);
        int maxCellX = (int) Math.floor((x + radius) / cellSize);
        int minCellY = (int) Math.floor((y - radius) / cellSize);
        int maxCellY = (int) Math.floor((y + radius) / cellSize);
        int minCellZ = (int) Math.floor((z - radius) / cellSize);
        int maxCellZ = (int) Math.floor((z + radius) / cellSize);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                    GridKey key = new GridKey(cellX, cellY, cellZ);
                    List<GridEntry<T>> entries = grid.get(key);

                    if (entries != null) {
                        for (GridEntry<T> entry : entries) {
                            float dx = entry.x - x;
                            float dy = entry.y - y;
                            float dz = entry.z - z;
                            float distSquared = dx * dx + dy * dy + dz * dz;

                            if (distSquared <= radiusSquared) {
                                results.add(entry);
                            }
                        }
                    }
                }
            }
        }

        return results;
    }

    public void clear() {
        grid.clear();
    }

    public int size() {
        return grid.values().stream()
            .mapToInt(List::size)
            .sum();
    }

    private GridKey getGridKey(float x, float y, float z) {
        return new GridKey(
            (int) Math.floor(x / cellSize),
            (int) Math.floor(y / cellSize),
            (int) Math.floor(z / cellSize)
        );
    }

    private record GridKey(int x, int y, int z) {}

    public static class GridEntry<T> {
        public final T object;
        public float x, y, z;

        public GridEntry(T object, float x, float y, float z) {
            this.object = object;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public float getX() { return x; }
        public float getY() { return y; }
        public float getZ() { return z; }
        public T getObject() { return object; }
    }
}

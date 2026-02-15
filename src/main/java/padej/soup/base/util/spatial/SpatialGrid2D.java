package padej.soup.base.util.spatial;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SpatialGrid2D<T> {
    private final float cellSize;
    private final Map<GridKey2D, List<GridEntry2D<T>>> grid;

    public SpatialGrid2D(float cellSize) {
        this.cellSize = cellSize;
        this.grid = new ConcurrentHashMap<>();
    }

    public void insert(T object, float x, float y) {
        GridKey2D key = getGridKey(x, y);
        grid.computeIfAbsent(key, k -> new ArrayList<>())
            .add(new GridEntry2D<>(object, x, y));
    }

    public void update(T object, float oldX, float oldY, float newX, float newY) {
        GridKey2D oldKey = getGridKey(oldX, oldY);
        GridKey2D newKey = getGridKey(newX, newY);

        if (oldKey.equals(newKey)) {
            List<GridEntry2D<T>> entries = grid.get(oldKey);
            if (entries != null) {
                for (GridEntry2D<T> entry : entries) {
                    if (entry.object.equals(object)) {
                        entry.x = newX;
                        entry.y = newY;
                        return;
                    }
                }
            }
        } else {
            remove(object, oldX, oldY);
            insert(object, newX, newY);
        }
    }

    public void remove(T object, float x, float y) {
        GridKey2D key = getGridKey(x, y);
        List<GridEntry2D<T>> entries = grid.get(key);
        if (entries != null) {
            entries.removeIf(entry -> entry.object.equals(object));
            if (entries.isEmpty()) {
                grid.remove(key);
            }
        }
    }

    public List<GridEntry2D<T>> queryRadiusWithPositions(float x, float y, float radius) {
        List<GridEntry2D<T>> results = new ArrayList<>();
        float radiusSquared = radius * radius;

        int minCellX = (int) Math.floor((x - radius) / cellSize);
        int maxCellX = (int) Math.floor((x + radius) / cellSize);
        int minCellY = (int) Math.floor((y - radius) / cellSize);
        int maxCellY = (int) Math.floor((y + radius) / cellSize);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                GridKey2D key = new GridKey2D(cellX, cellY);
                List<GridEntry2D<T>> entries = grid.get(key);

                if (entries != null) {
                    for (GridEntry2D<T> entry : entries) {
                        float dx = entry.x - x;
                        float dy = entry.y - y;
                        float distSquared = dx * dx + dy * dy;

                        if (distSquared <= radiusSquared) {
                            results.add(entry);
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

    private GridKey2D getGridKey(float x, float y) {
        return new GridKey2D(
            (int) Math.floor(x / cellSize),
            (int) Math.floor(y / cellSize)
        );
    }

    private static class GridKey2D {
        final int x, y;

        GridKey2D(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            GridKey2D that = (GridKey2D) o;
            return x == that.x && y == that.y;
        }

        @Override
        public int hashCode() {
            return 31 * x + y;
        }
    }

    public static class GridEntry2D<T> {
        private final T object;
        private float x, y;

        GridEntry2D(T object, float x, float y) {
            this.object = object;
            this.x = x;
            this.y = y;
        }

        public T getObject() {
            return object;
        }

        public float getX() {
            return x;
        }

        public float getY() {
            return y;
        }
    }
}

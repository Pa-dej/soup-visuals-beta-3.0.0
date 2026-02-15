package padej.soup.base.util.spatial;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BlockCollisionGrid {
    private final SpatialGrid3D<BlockPos> grid;
    private final Set<BlockPos> trackedBlocks;
    private final float cellSize = 1.0f;

    private final float collisionRadius;
    private final float repulsionStrength;

    private double lastUpdateX = Double.NaN;
    private double lastUpdateY = Double.NaN;
    private double lastUpdateZ = Double.NaN;
    private int ticksSinceUpdate = 0;
    private static final int UPDATE_INTERVAL = 5;
    private static final double MOVEMENT_THRESHOLD = 3.0;

    public BlockCollisionGrid(float collisionRadius, float repulsionStrength) {
        this.grid = new SpatialGrid3D<>(cellSize);
        this.trackedBlocks = new HashSet<>();
        this.collisionRadius = collisionRadius;
        this.repulsionStrength = repulsionStrength;
    }

    public void updateBlocks(World world, double centerX, double centerY, double centerZ, int radius) {
        if (world == null) return;

        ticksSinceUpdate++;
        if (ticksSinceUpdate < UPDATE_INTERVAL) {
            if (!Double.isNaN(lastUpdateX)) {
                double dx = centerX - lastUpdateX;
                double dy = centerY - lastUpdateY;
                double dz = centerZ - lastUpdateZ;
                double distSq = dx * dx + dy * dy + dz * dz;

                if (distSq < MOVEMENT_THRESHOLD * MOVEMENT_THRESHOLD) {
                    return;
                }
            } else {
                return;
            }
        }

        ticksSinceUpdate = 0;
        lastUpdateX = centerX;
        lastUpdateY = centerY;
        lastUpdateZ = centerZ;

        int optimizedRadius = Math.min(radius, 10);

        Set<BlockPos> newBlocks = new HashSet<>();

        int minX = (int) Math.floor(centerX - optimizedRadius);
        int maxX = (int) Math.floor(centerX + optimizedRadius);
        int minY = (int) Math.floor(centerY - optimizedRadius);
        int maxY = (int) Math.floor(centerY + optimizedRadius);
        int minZ = (int) Math.floor(centerZ - optimizedRadius);
        int maxZ = (int) Math.floor(centerZ + optimizedRadius);

        minY = Math.max(-64, minY);
        maxY = Math.min(319, maxY);

        double radiusSq = optimizedRadius * optimizedRadius;

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double dx = x + 0.5 - centerX;
                    double dy = y + 0.5 - centerY;
                    double dz = z + 0.5 - centerZ;
                    if (dx * dx + dy * dy + dz * dz > radiusSq) {
                        continue;
                    }

                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = world.getBlockState(pos);

                    if (!state.isAir() && state.isSolidBlock(world, pos)) {
                        newBlocks.add(pos);
                    }
                }
            }
        }

        for (BlockPos pos : trackedBlocks) {
            if (!newBlocks.contains(pos)) {
                grid.remove(pos, pos.getX() + 0.5f, pos.getY() + 0.5f, pos.getZ() + 0.5f);
            }
        }

        for (BlockPos pos : newBlocks) {
            if (!trackedBlocks.contains(pos)) {
                grid.insert(pos, pos.getX() + 0.5f, pos.getY() + 0.5f, pos.getZ() + 0.5f);
            }
        }

        trackedBlocks.clear();
        trackedBlocks.addAll(newBlocks);
    }

    public float[] calculateRepulsion(float particleX, float particleY, float particleZ) {
        float[] force = {0f, 0f, 0f};

        List<SpatialGrid3D.GridEntry<BlockPos>> nearbyBlocks =
            grid.queryRadiusWithPositions(particleX, particleY, particleZ, collisionRadius);

        if (nearbyBlocks.isEmpty()) {
            return force;
        }

        for (SpatialGrid3D.GridEntry<BlockPos> entry : nearbyBlocks) {
            float blockX = entry.getX();
            float blockY = entry.getY();
            float blockZ = entry.getZ();

            float dx = particleX - blockX;
            float dy = particleY - blockY;
            float dz = particleZ - blockZ;

            float distSq = dx * dx + dy * dy + dz * dz;

            if (distSq < 0.01f) {
                distSq = 0.01f;
            }

            float dist = (float) Math.sqrt(distSq);

            float strength = repulsionStrength * (1.0f - (dist / collisionRadius));

            if (strength > 0) {
                float invDist = 1.0f / dist;
                force[0] += (dx * invDist) * strength;
                force[1] += (dy * invDist) * strength;
                force[2] += (dz * invDist) * strength;
            }
        }

        return force;
    }

    public boolean hasCollision(float x, float y, float z) {
        List<BlockPos> nearby = grid.queryRadius(x, y, z, collisionRadius);
        return !nearby.isEmpty();
    }

    public void clear() {
        grid.clear();
        trackedBlocks.clear();
    }

    public int getBlockCount() {
        return trackedBlocks.size();
    }
}

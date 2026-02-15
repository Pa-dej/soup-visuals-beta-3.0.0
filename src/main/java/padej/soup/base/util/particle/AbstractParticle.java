package padej.soup.base.util.particle;

import padej.soup.base.util.spatial.BlockCollisionGrid;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

public abstract class AbstractParticle {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();
    protected float x, y, z;
    protected float px, py, pz;

    protected float motionX, motionY, motionZ;

    protected float rotationAngle;
    protected float prevRotationAngle;
    protected float rotationSpeed;

    protected long time;
    protected float lifeTime;
    protected int age;
    protected int maxAge;

    protected Color color;
    protected float scale;

    protected float cachedAlpha = 1f;

    protected boolean isVisible = true;
    protected int ticksSinceLastUpdate = 0;

    protected int colorOffset;

    protected String physicsMode;
    protected boolean enableCollision;

    public AbstractParticle(float x, float y, float z, Color color, float rotationAngle, float rotationSpeed,
                           float lifeTime, float scale, String physicsMode, boolean enableCollision) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.px = x;
        this.py = y;
        this.pz = z;
        this.color = color;
        this.rotationAngle = rotationAngle;
        this.rotationSpeed = rotationSpeed;
        this.time = System.currentTimeMillis();
        this.lifeTime = lifeTime;
        this.scale = scale;
        this.physicsMode = physicsMode;
        this.enableCollision = enableCollision;

        this.colorOffset = ThreadLocalRandom.current().nextInt(3600);

        if (lifeTime > 0) {
            this.maxAge = (int) (lifeTime * 20);
            this.age = this.maxAge + ThreadLocalRandom.current().nextInt(21);
        } else {
            this.age = ThreadLocalRandom.current().nextInt(100, 201);
            this.maxAge = this.age;
        }
    }

    protected void initMotion(float speed) {
        boolean isDrop = "Fall".equals(physicsMode);
        boolean isEmerge = "Emerge".equals(physicsMode);

        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (isDrop) {
            this.motionX = 0;
            this.motionY = (float) (random.nextDouble(-0.2, -0.05));
            this.motionZ = 0;
        } else if (isEmerge) {
            this.motionX = (float) (random.nextDouble(-0.2, 0.2));
            this.motionY = (float) (random.nextDouble(0.4, 0.7));
            this.motionZ = (float) (random.nextDouble(-0.2, 0.2));
        } else {
            this.motionX = (float) (random.nextDouble(-0.4, 0.4));
            this.motionY = (float) (random.nextDouble(-0.1, 0.1));
            this.motionZ = (float) (random.nextDouble(-0.4, 0.4));
        }
    }

    public boolean update(long currentTime, boolean isVisible) {
        return update(currentTime, isVisible, null);
    }

    public boolean update(long currentTime, boolean isVisible, BlockCollisionGrid collisionGrid) {
        this.isVisible = isVisible;

        if (!isVisible) {
            ticksSinceLastUpdate++;
            if (ticksSinceLastUpdate < 20) {
                return false;
            }
            age -= ticksSinceLastUpdate;
            ticksSinceLastUpdate = 0;
        } else {
            age--;
            ticksSinceLastUpdate = 0;
        }

        if (age < 0) {
            return true;
        }

        px = x;
        py = y;
        pz = z;

        if (enableCollision && collisionGrid != null) {
            float[] repulsion = collisionGrid.calculateRepulsion(x, y, z);
            motionX += repulsion[0];
            motionY += repulsion[1];
            motionZ += repulsion[2];
        }

        x += motionX;
        y += motionY;
        z += motionZ;

        motionX *= 0.9f;
        motionZ *= 0.9f;

        if ("Fly".equals(physicsMode)) {
            motionY *= 0.9f;
            motionY -= 0.001f;
        } else if ("Emerge".equals(physicsMode)) {
            motionY *= 0.85f;
        } else {
            motionY -= 0.001f;
        }

        prevRotationAngle = rotationAngle;
        rotationAngle += rotationSpeed;

        updateAlpha(currentTime);

        return false;
    }

    protected void updateAlpha(long currentTime) {
        cachedAlpha = (float) age / (float) maxAge;
    }


    public abstract void render(MatrixStack matrixStack, long currentTime);

    public float getX() { return x; }
    public float getY() { return y; }
    public float getZ() { return z; }
    public float getPx() { return px; }
    public float getPy() { return py; }
    public float getPz() { return pz; }
    public long getTime() { return time; }
    public float getLifeTime() { return lifeTime; }
    public Color getColor() { return color; }
    public float getScale() { return scale; }

    public float getAlpha() { return cachedAlpha; }

    public int getColorOffset() { return colorOffset; }

    public boolean isVisible() { return isVisible; }
}

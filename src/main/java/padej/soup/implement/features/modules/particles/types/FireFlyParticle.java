package padej.soup.implement.features.modules.particles.types;

import lombok.Getter;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class FireFlyParticle implements QuickImports {
    @Getter
    private final List<FireFlyTrail> trails = new ArrayList<>();

    private float prevPosX, prevPosY, prevPosZ;
    @Getter
    private float posX;
    @Getter
    private float posY;
    @Getter
    private float posZ;
    private float motionX, motionY, motionZ;
    private int age;
    private final int maxAge;
    private final Color color;
    private final int[] customColors;
    private final float size;
    private final int trailLength;
    @Getter
    private boolean visible = true;

    public FireFlyParticle(float posX, float posY, float posZ, Color color, int[] customColors, float size, int trailLength) {
        this.posX = posX;
        this.posY = posY;
        this.posZ = posZ;
        this.prevPosX = posX;
        this.prevPosY = posY;
        this.prevPosZ = posZ;

        ThreadLocalRandom random = ThreadLocalRandom.current();
        this.motionX = (float) ((random.nextDouble() * 2 - 1) * 0.2);
        this.motionY = (float) ((random.nextDouble() * 2 - 1) * 0.1);
        this.motionZ = (float) ((random.nextDouble() * 2 - 1) * 0.2);

        this.age = random.nextInt(100, 301);
        this.maxAge = this.age;
        this.color = color;
        this.customColors = customColors;
        this.size = size;
        this.trailLength = trailLength;
    }

    public boolean tick(java.util.function.Predicate<FireFlyParticle> visibilityChecker) {
        if (mc.player == null || mc.world == null) {
            return true;
        }

        if (visibilityChecker != null) {
            this.visible = visibilityChecker.test(this);
        }

        double distSq = mc.player.squaredDistanceTo(posX, posY, posZ);
        if (!visible) {
            age -= 2;
        } else if (distSq > 100) {
            age -= 4;
        } else if (!mc.world.getBlockState(new BlockPos((int) posX, (int) posY, (int) posZ)).isAir()) {
            age -= 8;
        } else {
            age--;
        }

        if (age < 0) {
            return true;
        }

        trails.removeIf(FireFlyTrail::update);

        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;

        posX += motionX;
        posY += motionY;
        posZ += motionZ;

        Vec3d lastPos = trails.isEmpty()
            ? new Vec3d(prevPosX, prevPosY, prevPosZ)
            : trails.getLast().currentPos;
        trails.add(new FireFlyTrail(
            lastPos,
            new Vec3d(posX, posY, posZ),
            color,
            0.3f,
                trailLength
        ));

        motionX *= 0.99f;
        motionY *= 0.99f;
        motionZ *= 0.99f;

        return false;
    }

    private int getGradientColor(float trailPosition, float alpha) {
        if (customColors == null || customColors.length == 0) {
            return ColorUtil.replAlpha(color.getRGB(), (int) (alpha * 255));
        }

        if (customColors.length == 1) {
            return ColorUtil.replAlpha(customColors[0], (int) (alpha * 255));
        }

        float normalizedPosition = Math.max(0.0f, Math.min(1.0f, trailPosition));

        float totalSegments = customColors.length - 1;
        float scaledPosition = normalizedPosition * totalSegments;

        int segmentIndex = Math.min((int) Math.floor(scaledPosition), customColors.length - 2);
        float localPosition = scaledPosition - segmentIndex;

        int color1 = customColors[segmentIndex];
        int color2 = customColors[segmentIndex + 1];

        int interpolated = interpolateColor(color1, color2, localPosition);
        return ColorUtil.replAlpha(interpolated, (int) (alpha * 255));
    }

    private int interpolateColor(int color1, int color2, float factor) {
        int a1 = (color1 >> 24) & 0xFF;
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;

        int a2 = (color2 >> 24) & 0xFF;
        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;

        int a = (int) (a1 + (a2 - a1) * factor);
        int r = (int) (r1 + (r2 - r1) * factor);
        int g = (int) (g1 + (g2 - g1) * factor);
        int b = (int) (b1 + (b2 - b1) * factor);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public void render(MatrixStack stack) {
        if (trails.isEmpty()) {
            return;
        }

        Camera camera = mc.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getPos();
        float tickDelta = mc.getRenderTickCounter().getTickDelta(true);

        int totalTrails = trails.size();
        for (int i = 0; i < totalTrails; i++) {
            FireFlyTrail trail = trails.get(i);

            MatrixStack matrices = new MatrixStack();
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));

            Vec3d pos = trail.interpolate(tickDelta);
            matrices.translate(pos.x - cameraPos.x, pos.y - cameraPos.y, pos.z - cameraPos.z);

            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
            Matrix4f matrix = matrices.peek().getPositionMatrix();

            float particleAlpha = (float) age / (float) maxAge;
            float trailAlpha = (float) trail.animation(tickDelta);
            float finalAlpha = particleAlpha * trailAlpha;

            float trailPosition = 1.0f - ((float) i / totalTrails);

            int colorWithAlpha;
            if (customColors != null && customColors.length > 1) {
                colorWithAlpha = getGradientColor(trailPosition, finalAlpha);
            } else {
                colorWithAlpha = ColorUtil.replAlpha(color.getRGB(), (int) (finalAlpha * 255));
            }

            ParticleBatchRenderer.queueFireflyTrail(
                matrix, size, colorWithAlpha
            );
        }
    }

    public static class FireFlyTrail {
        private Vec3d prevPos;
        public Vec3d currentPos;
        private final Color color;
        private int ticks, prevTicks;
        private final int maxLifetime;

        public FireFlyTrail(Vec3d from, Vec3d to, Color color, float entityHeight, int trailLength) {
            this.prevPos = from;
            this.currentPos = to;
            this.ticks = trailLength;
            this.maxLifetime = trailLength;
            this.color = color;
        }

        public Vec3d interpolate(float pt) {
            double x = prevPos.x + ((currentPos.x - prevPos.x) * pt);
            double y = prevPos.y + ((currentPos.y - prevPos.y) * pt);
            double z = prevPos.z + ((currentPos.z - prevPos.z) * pt);
            return new Vec3d(x, y, z);
        }

        public double animation(float pt) {
            float currentTicks = this.prevTicks + (this.ticks - this.prevTicks) * pt;
            return Math.max(0, currentTicks / maxLifetime);
        }

        public boolean update() {
            this.prevTicks = this.ticks;
            this.prevPos = this.currentPos;
            return this.ticks-- <= 0;
        }
    }
}

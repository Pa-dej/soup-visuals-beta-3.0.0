package padej.soup.implement.features.modules.particles.types;

import lombok.Getter;
import padej.soup.api.feature.module.IParticleModule;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.particle.AbstractParticle;
import padej.soup.implement.features.modules.particles.render.ParticleRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.awt.*;

public class WorldParticle extends AbstractParticle {
    @Getter
    private final String particleMode;
    private final String glyphTexture;
    @Getter
    private final float health;
    private final IParticleModule module;

    public WorldParticle(float x, float y, float z, Color color, float rotationAngle, float rotationSpeed,
                        float health, String mode, String physics, String glyphTexture,
                        float lifeTime, float scale, float speed, IParticleModule module) {
        super(x, y, z, color, rotationAngle, rotationSpeed, lifeTime, scale, physics, !mode.equals("Network"));
        this.health = health;
        this.particleMode = mode;
        this.glyphTexture = glyphTexture;
        this.module = module;

        initMotion(speed);
    }

    @Override
    public void render(MatrixStack matrixStack, long currentTime) {
        float size = scale;
        float renderScale = particleMode.equals("Text") ? 0.025f * size : 0.07f;

        float alpha = cachedAlpha;

        final double posX = MathUtil.interpolate(px, x);
        final double posY = MathUtil.interpolate(py, y);
        final double posZ = MathUtil.interpolate(pz, z);

        final float interpolatedAngle = MathUtil.interpolate(prevRotationAngle, rotationAngle);

        matrixStack.push();
        matrixStack.translate(posX, posY, posZ);
        matrixStack.scale(renderScale, renderScale, renderScale);

        matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-mc.gameRenderer.getCamera().getYaw()));
        matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(mc.gameRenderer.getCamera().getPitch()));

        matrixStack.translate(size / 2, size / 2, size / 2);

        boolean isZAxisLocked = particleMode.equals("Text") || particleMode.equals("Flame");

        if (isZAxisLocked) {
            matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
        } else if (!particleMode.equals("Cube")) {
            matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(interpolatedAngle));
        }

        if (!particleMode.equals("Cube") && !particleMode.equals("Pyramid")) {
            matrixStack.translate(-size / 2, -size / 2, -size / 2);
            ParticleRenderer.render(matrixStack, particleMode, size, alpha, color, glyphTexture, health, module, colorOffset);
        } else if (particleMode.equals("Cube")) {
            ParticleRenderer.drawCubeBloom(matrixStack, size, alpha, module, color, colorOffset);

            matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(interpolatedAngle));
            matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(interpolatedAngle * 0.7f));

            ParticleRenderer.render(matrixStack, particleMode, size, alpha, color, glyphTexture, health, module, colorOffset);
        } else {
            ParticleRenderer.drawPyramidBloom(matrixStack, size, alpha, module, color, colorOffset);

            matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(interpolatedAngle));

            ParticleRenderer.render(matrixStack, particleMode, size, alpha, color, glyphTexture, health, module, colorOffset);
        }

        matrixStack.pop();
    }
}

package padej.soup.implement.features.draggables.particles;

import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.features.modules.hud.TargetHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.implement.features.modules.particles.ParticleData;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;

import java.awt.*;

public class TargetHudParticle {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public float x, y;
    public float px, py;

    private final float spawnX, spawnY;

    public float motionX, motionY;

    private final float baseSpeed;
    private final float maxRadius;

    public float size;
    private float cachedAlpha;

    private float rotation;
    private float prevRotation;
    private float rotationSpeed;

    private int age;
    private final int maxAge;

    private final ParticleType type;
    private final Color color;
    private final net.minecraft.util.Identifier cachedTexture;

    private final String physicsMode;

    public enum ParticleType {
        STARS,
        HEARTS,
        BLOOM,
        GLYPH,
        THINGS,
        BLINK,
        CORON,
        DOLLAR,
        FLAME,
        GEOMETRIC,
        SNOWFLAKE,
        LOGO,
        VIRUS,
        SOUPAPI_OLD,
        SWORD,

        CUBE,
        PYRAMID,

        NETWORK2D
    }

    public TargetHudParticle(float x, float y, float motionX, float motionY,
                            float size, Color color, ParticleType type,
                            float lifetime, float baseSpeed, float maxRadius, String physicsMode) {
        this.x = x;
        this.y = y;
        this.px = x;
        this.py = y;
        this.spawnX = x;
        this.spawnY = y;
        this.motionX = motionX;
        this.motionY = motionY;
        this.baseSpeed = baseSpeed;
        this.maxRadius = maxRadius;
        this.size = size;
        this.color = color;
        this.type = type;
        this.physicsMode = physicsMode;
        this.cachedAlpha = 1.0f;

        this.cachedTexture = getCachedTextureForType();

        int baseAge = (int) (lifetime * 20);
        int variance = (int) (baseAge * 0.2);
        this.age = baseAge + (int) (Math.random() * variance);
        this.maxAge = this.age;

        this.rotation = (float) (Math.random() * 360);
        this.prevRotation = this.rotation;
        this.rotationSpeed = (float) (Math.random() * 4 - 2);
    }

    private net.minecraft.util.Identifier getCachedTextureForType() {
        return switch (type) {
            case STARS -> net.minecraft.util.Identifier.of("textures/particles/star.png");
            case HEARTS -> net.minecraft.util.Identifier.of("textures/particles/heart.png");
            case BLOOM -> net.minecraft.util.Identifier.of("textures/particles/firefly.png");
            case GLYPH -> {
                String glyphTexture = ParticleData.getRandomGlyphTexture();
                yield net.minecraft.util.Identifier.of("textures/particles/glyph/" + glyphTexture);
            }
            case THINGS -> {
                String glyphAltTexture = ParticleData.getRandomGlyphAltTexture();
                yield net.minecraft.util.Identifier.of("textures/particles/glyph_alt/" + glyphAltTexture);
            }
            case BLINK -> net.minecraft.util.Identifier.of("textures/particles/blink.png");
            case CORON -> net.minecraft.util.Identifier.of("textures/particles/coron.png");
            case DOLLAR -> net.minecraft.util.Identifier.of("textures/particles/dollar.png");
            case FLAME -> net.minecraft.util.Identifier.of("textures/particles/flame.png");
            case GEOMETRIC -> net.minecraft.util.Identifier.of("textures/particles/geometric.png");
            case SNOWFLAKE -> net.minecraft.util.Identifier.of("textures/particles/snowflake.png");
            case LOGO -> net.minecraft.util.Identifier.of("textures/particles/soupapi_3.png");
            case VIRUS -> net.minecraft.util.Identifier.of("textures/particles/virus.png");
            case SOUPAPI_OLD -> net.minecraft.util.Identifier.of("textures/vanilla/soupapi_old.png");
            case SWORD -> net.minecraft.util.Identifier.of("textures/vanilla/sword.png");
            default -> null;
        };
    }

    public boolean update() {
        age--;
        if (age < 0) {
            return true;
        }

        px = x;
        py = y;

        float dx = x - spawnX;
        float dy = y - spawnY;
        float currentDistance = (float) Math.sqrt(dx * dx + dy * dy);

        float distanceRatio = Math.min(1.0f, currentDistance / maxRadius);
        float speedMultiplier = baseSpeed * (1.0f - distanceRatio * distanceRatio);

        float adjustedMotionX = motionX * speedMultiplier;
        float adjustedMotionY = motionY * speedMultiplier;

        x += adjustedMotionX;
        y += adjustedMotionY;

        motionX *= 0.9f;
        motionY *= 0.9f;

        if ("Fly".equals(physicsMode)) {
            motionY *= 0.9f;
        }

        if (currentDistance < maxRadius * 0.8f) {
            motionY += 0.001f;
        }

        prevRotation = rotation;
        rotation += rotationSpeed;

        cachedAlpha = (float) age / (float) maxAge;

        return false;
    }

    public void render(MatrixStack matrices, float hudX, float hudY, float depthFactor) {
        TargetHud module = TargetHud.getInstance();
        if (!module.particles.isValue()) return;

        matrices.push();

        float interpolatedX = MathUtil.interpolate(px, x);
        float interpolatedY = MathUtil.interpolate(py, y);
        float renderX = interpolatedX + hudX;
        float renderY = interpolatedY + hudY;

        matrices.translate(renderX, renderY, 0);

        float finalScale = (float) size * depthFactor;
        matrices.scale(finalScale, finalScale, finalScale);

        if (is2DParticle()) {
            float interpolatedRotation = MathUtil.interpolate(prevRotation, rotation);
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(interpolatedRotation));
            render2D(matrices);
        } else {
            renderBloomEffect(matrices);

            float interpolatedRotation = MathUtil.interpolate(prevRotation, rotation);
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(interpolatedRotation));
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(interpolatedRotation * 0.7f));

            render3D(matrices);
        }

        matrices.pop();
    }

    private boolean is2DParticle() {
        return type != ParticleType.CUBE && type != ParticleType.PYRAMID && type != ParticleType.NETWORK2D;
    }

    public boolean isNetworkParticle() {
        return type == ParticleType.NETWORK2D;
    }

    private void render2D(MatrixStack matrices) {
        if (type == ParticleType.NETWORK2D) {
            return;
        }

        renderTexturedParticle(matrices);
    }

    private void renderTexturedParticle(MatrixStack matrices) {
        net.minecraft.util.Identifier texture = getTextureForType();
        if (texture == null) return;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(
            org.lwjgl.opengl.GL11.GL_SRC_ALPHA,
            org.lwjgl.opengl.GL11.GL_ONE
        );
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_TEX);

        RenderSystem.setShaderColor(
            color.getRed() / 255f,
            color.getGreen() / 255f,
            color.getBlue() / 255f,
            cachedAlpha
        );

        float halfSize = 0.5f;
        net.minecraft.client.render.Tessellator tessellator = net.minecraft.client.render.Tessellator.getInstance();
        net.minecraft.client.render.BufferBuilder bufferBuilder = tessellator.begin(
            net.minecraft.client.render.VertexFormat.DrawMode.QUADS,
            net.minecraft.client.render.VertexFormats.POSITION_TEXTURE
        );

        org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
        bufferBuilder.vertex(matrix, -halfSize, halfSize, 0).texture(0, 1);
        bufferBuilder.vertex(matrix, halfSize, halfSize, 0).texture(1, 1);
        bufferBuilder.vertex(matrix, halfSize, -halfSize, 0).texture(1, 0);
        bufferBuilder.vertex(matrix, -halfSize, -halfSize, 0).texture(0, 0);

        net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void render3D(MatrixStack matrices) {
        int colorWithAlpha = (color.getRGB() & 0x00FFFFFF) | ((int)(cachedAlpha * 255) << 24);

        if (type == ParticleType.CUBE) {
            ParticleBatchRenderer.queueCubeParticle(
                matrices, 1.0f, cachedAlpha, colorWithAlpha
            );
        } else if (type == ParticleType.PYRAMID) {
            ParticleBatchRenderer.queuePyramidParticle(
                matrices, 1.0f, cachedAlpha, colorWithAlpha
            );
        }
    }

    private void renderBloomEffect(MatrixStack matrices) {
        net.minecraft.util.Identifier bloomTexture = net.minecraft.util.Identifier.of("textures/particles/bloom/bloom_small.png");

        matrices.push();

        float bloomSize = 1.0f * 5f;

        matrices.translate(-bloomSize / 2, -bloomSize / 2, 0);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(
            org.lwjgl.opengl.GL11.GL_SRC_ALPHA,
            org.lwjgl.opengl.GL11.GL_ONE
        );
        RenderSystem.setShaderTexture(0, bloomTexture);
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_TEX_COLOR);

        int r = color.getRed();
        int g = color.getGreen();
        int b = color.getBlue();
        int a = (int) (cachedAlpha * 255);

        net.minecraft.client.render.Tessellator tessellator = net.minecraft.client.render.Tessellator.getInstance();
        net.minecraft.client.render.BufferBuilder bufferBuilder = tessellator.begin(
            net.minecraft.client.render.VertexFormat.DrawMode.QUADS,
            net.minecraft.client.render.VertexFormats.POSITION_TEXTURE_COLOR
        );

        org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
        bufferBuilder.vertex(matrix, 0, bloomSize, 0).texture(0, 1).color(r, g, b, a);
        bufferBuilder.vertex(matrix, bloomSize, bloomSize, 0).texture(1, 1).color(r, g, b, a);
        bufferBuilder.vertex(matrix, bloomSize, 0, 0).texture(1, 0).color(r, g, b, a);
        bufferBuilder.vertex(matrix, 0, 0, 0).texture(0, 0).color(r, g, b, a);

        net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();

        matrices.pop();
    }

    public float getAlpha() {
        return cachedAlpha;
    }

    public static ParticleType parseType(String modeName) {
        return switch (modeName) {
            case "Stars" -> ParticleType.STARS;
            case "Hearts" -> ParticleType.HEARTS;
            case "Bloom" -> ParticleType.BLOOM;
            case "Glyph" -> ParticleType.GLYPH;
            case "Things" -> ParticleType.THINGS;
            case "Blink" -> ParticleType.BLINK;
            case "Coron" -> ParticleType.CORON;
            case "Dollar" -> ParticleType.DOLLAR;
            case "Flame" -> ParticleType.FLAME;
            case "Geometric" -> ParticleType.GEOMETRIC;
            case "Snowflake" -> ParticleType.SNOWFLAKE;
            case "Logo" -> ParticleType.LOGO;
            case "Virus" -> ParticleType.VIRUS;
            case "SoupAPI Old" -> ParticleType.SOUPAPI_OLD;
            case "Sword" -> ParticleType.SWORD;
            case "Cube" -> ParticleType.CUBE;
            case "Pyramid" -> ParticleType.PYRAMID;
            case "Network2D" -> ParticleType.NETWORK2D;
            default -> ParticleType.STARS;
        };
    }

    public ParticleType getType() {
        return type;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getPrevX() {
        return px;
    }

    public float getPrevY() {
        return py;
    }

    public float getRotation() {
        return rotation;
    }

    public float getPrevRotation() {
        return prevRotation;
    }

    public Color getColor() {
        return color;
    }

    public net.minecraft.util.Identifier getTextureForType() {
        return cachedTexture;
    }
}

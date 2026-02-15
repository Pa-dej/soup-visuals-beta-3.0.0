package padej.soup.base.util.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.implement.features.draggables.particles.TargetHudParticle;
import padej.soup.implement.features.modules.other.Trinket;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec2f;
import org.joml.Matrix4f;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class PhysicsIconRenderer implements QuickImports {
    private static final float TARGET_FRAME_TIME = 16.67f;

    private float posX;
    private float posY;
    private float velocityX;
    private float velocityY;

    private boolean isDragging = false;
    private float dragOffsetX;
    private float dragOffsetY;

    private final Deque<PositionRecord> positionHistory = new ArrayDeque<>();
    private final Deque<TrailFrame> trailFrames = new ArrayDeque<>();

    private float screenWidth;
    private float screenHeight;

    private long lastUpdateTime;
    private long lastBounceSoundTime = 0;
    private static final long BOUNCE_SOUND_COOLDOWN = 100;

    private long lastTrailSaveTime = 0;
    private static final long TRAIL_SAVE_INTERVAL = 16;

    private List<Rectangle> uiRectangles = new ArrayList<>();
    private final List<TargetHudParticle> particles = new ArrayList<>();

    private final CachedSettings cachedSettings = new CachedSettings();
    private long lastSettingsUpdate = 0;
    private static final long SETTINGS_CACHE_TIME = 50;

    private float cachedSpeed = 0f;

    public PhysicsIconRenderer(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        float iconSize = getIconSize();
        this.posX = screenWidth / 2f - iconSize / 2f;
        this.posY = 10;
        this.velocityX = 0;
        this.velocityY = 0;
        long currentTime = System.currentTimeMillis();
        this.lastUpdateTime = currentTime;
        this.lastTrailSaveTime = currentTime;
    }

    public void updateScreenSize(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }

    private void updateSettingsCache() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastSettingsUpdate < SETTINGS_CACHE_TIME) {
            return;
        }

        lastSettingsUpdate = currentTime;
        Trinket module = Trinket.getInstance();

        if (module != null && module.isEnabled()) {
            cachedSettings.iconSize = module.getIconSize().getValue();
            cachedSettings.gravity = module.getGravity().getValue();
            cachedSettings.weight = module.getWeight().getValue();
            cachedSettings.friction = module.getFriction().getValue();
            cachedSettings.bounce = module.getBounce().getValue();
            cachedSettings.groundFriction = module.getGroundFriction().getValue();
            cachedSettings.minSpeed = module.getMinSpeed().getValue();
            cachedSettings.trailLength = (int) module.getTrailLength().getValue();
            cachedSettings.trailEnabled = module.getEnableTrail().isValue();
            cachedSettings.trailSizeModifier = module.getTrailSizeModifier().getValue();

            cachedSettings.trailColor = module.getTrailColorMode().isSelected("Custom")
                    ? module.getTrailColor().getColor()
                    : ColorUtil.getClientColor();

            String iconType = module.getIconType().getSelected().toLowerCase();
            cachedSettings.iconTexture = Identifier.of("textures/trinket/" + iconType + ".png");

            cachedSettings.iconColor = module.getIconColorMode().isSelected("Custom")
                    ? module.getIconColor().getColor()
                    : ColorUtil.getClientColor();

            cachedSettings.moduleEnabled = true;
        } else {
            cachedSettings.iconSize = 16;
            cachedSettings.gravity = 0.5f;
            cachedSettings.weight = 1.0f;
            cachedSettings.friction = 0.98f;
            cachedSettings.bounce = 0.7f;
            cachedSettings.groundFriction = 0.9f;
            cachedSettings.minSpeed = 0.5f;
            cachedSettings.trailLength = 15;
            cachedSettings.trailEnabled = false;
            cachedSettings.trailSizeModifier = 1.0f;
            cachedSettings.trailColor = ColorUtil.getClientColor();
            cachedSettings.iconTexture = Identifier.of("textures/trinket/atom.png");
            cachedSettings.iconColor = 0xFFFFFFFF;
            cachedSettings.moduleEnabled = false;
        }
    }

    private float getIconSize() {
        return cachedSettings.iconSize;
    }

    private float getGravity() {
        return cachedSettings.gravity;
    }

    private float getWeight() {
        return cachedSettings.weight;
    }

    private float getFriction() {
        return cachedSettings.friction;
    }

    private float getBounce() {
        return cachedSettings.bounce;
    }

    private float getGroundFriction() {
        return cachedSettings.groundFriction;
    }

    private float getMinSpeed() {
        return cachedSettings.minSpeed;
    }

    private int getTrailLength() {
        return cachedSettings.trailLength;
    }

    private boolean isTrailEnabled() {
        return cachedSettings.trailEnabled;
    }

    private int getTrailColor() {
        return cachedSettings.trailColor;
    }

    private float getTrailSizeModifier() {
        return cachedSettings.trailSizeModifier;
    }

    private Identifier getIconTexture() {
        return cachedSettings.iconTexture;
    }

    private int getIconColor() {
        return cachedSettings.iconColor;
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateSettingsCache();

        this.screenWidth = mc.getWindow().getScaledWidth();
        this.screenHeight = mc.getWindow().getScaledHeight();

        long currentTime = System.currentTimeMillis();
        float deltaTime = (currentTime - lastUpdateTime);
        lastUpdateTime = currentTime;

        float timeMultiplier = deltaTime / TARGET_FRAME_TIME;

        saveCurrentFrame();

        updatePhysics(timeMultiplier);

        MatrixStack matrices = context.getMatrices();
        matrices.push();

        renderTrails(matrices);

        updateAndRenderParticles(matrices, timeMultiplier);

        float iconSize = getIconSize();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        drawTexture(matrices, posX, posX + iconSize, posY, posY + iconSize, (int) iconSize, (int) iconSize, (int) iconSize, (int) iconSize, getIconTexture(), getIconColor());
        RenderSystem.disableBlend();

        matrices.pop();
    }

    private void drawTexture(MatrixStack matrix,
                             float x1, float x2,
                             float y1, float y2,
                             int regionWidth,
                             int regionHeight,
                             int textureWidth,
                             int textureHeight,
                             Identifier texture,
                             int color) {
        float u1 = ((float) 0 + 0.0F) / (float) textureWidth;
        float u2 = ((float) 0 + (float) regionWidth) / (float) textureWidth;
        float v1 = ((float) 0 + 0.0F) / (float) textureHeight;
        float v2 = ((float) 0 + (float) regionHeight) / (float) textureHeight;

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = (color >> 24) & 0xFF;

        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        Matrix4f matrix4f = matrix.peek().getPositionMatrix();
        buffer.vertex(matrix4f, x1, y1, 0).texture(u1, v1).color(r, g, b, a);
        buffer.vertex(matrix4f, x1, y2, 0).texture(u1, v2).color(r, g, b, a);
        buffer.vertex(matrix4f, x2, y2, 0).texture(u2, v2).color(r, g, b, a);
        buffer.vertex(matrix4f, x2, y1, 0).texture(u2, v1).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void renderTrails(MatrixStack matrices) {
        if (!isTrailEnabled() || trailFrames.isEmpty()) return;

        float minSpeed = getMinSpeed();

        if (cachedSpeed < minSpeed) {
            return;
        }

        float speedFactor = Math.min(cachedSpeed / 10f, 1f);

        Matrix4f matrix4f = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        RenderSystem.setShaderTexture(0, Identifier.of("textures/particles/bloom/bloom.png"));

        int trailColor = getTrailColor();
        int r = (trailColor >> 16) & 0xFF;
        int g = (trailColor >> 8) & 0xFF;
        int b = trailColor & 0xFF;

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

        float iconSize = getIconSize();
        float sizeModifier = getTrailSizeModifier();

        int interpolationSteps = 4;
        long currentTime = System.currentTimeMillis();

        int totalTrailPoints = trailFrames.size() * (interpolationSteps + 1) + interpolationSteps;
        int pointIndex = 0;

        renderTrailPointBatched(buffer, matrix4f, posX, posY, pointIndex++, totalTrailPoints, speedFactor, iconSize, sizeModifier, r, g, b);

        if (!trailFrames.isEmpty()) {
            TrailFrame firstFrame = trailFrames.getFirst();

            for (int j = 1; j <= interpolationSteps; j++) {
                float t = (float) j / (interpolationSteps + 1);
                float interpX = posX + (firstFrame.x - posX) * t;
                float interpY = posY + (firstFrame.y - posY) * t;
                renderTrailPointBatched(buffer, matrix4f, interpX, interpY, pointIndex++, totalTrailPoints, speedFactor, iconSize, sizeModifier, r, g, b);
            }
        }

        Object[] frames = trailFrames.toArray();
        for (int i = 0; i < frames.length; i++) {
            TrailFrame currentFrame = (TrailFrame) frames[i];

            renderTrailPointBatched(buffer, matrix4f, currentFrame.x, currentFrame.y, pointIndex++, totalTrailPoints, speedFactor, iconSize, sizeModifier, r, g, b);

            if (i < frames.length - 1) {
                TrailFrame nextFrame = (TrailFrame) frames[i + 1];

                for (int j = 1; j <= interpolationSteps; j++) {
                    float t = (float) j / (interpolationSteps + 1);
                    float interpX = currentFrame.x + (nextFrame.x - currentFrame.x) * t;
                    float interpY = currentFrame.y + (nextFrame.y - currentFrame.y) * t;
                    renderTrailPointBatched(buffer, matrix4f, interpX, interpY, pointIndex++, totalTrailPoints, speedFactor, iconSize, sizeModifier, r, g, b);
                }
            }
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void renderTrailPointBatched(BufferBuilder buffer, Matrix4f matrix4f, float posX, float posY, int index, int totalPoints,
                                         float speedFactor, float iconSize, float sizeModifier, int r, int g, int b) {
        float progress = (float) index / totalPoints;

        float size = iconSize * (1 - progress * 0.66f) * speedFactor * sizeModifier + 10;

        float trailGradient = 1.0f - progress;
        float opacity = trailGradient * speedFactor * 0.8f;
        int a = (int) (opacity * 255);

        if (a > 0) {
            float x = posX + iconSize / 2f - size / 2;
            float y = posY + iconSize / 2f - size / 2;

            buffer.vertex(matrix4f, x, y, 0).texture(0, 0).color(r, g, b, a);
            buffer.vertex(matrix4f, x, y + size, 0).texture(0, 1).color(r, g, b, a);
            buffer.vertex(matrix4f, x + size, y + size, 0).texture(1, 1).color(r, g, b, a);
            buffer.vertex(matrix4f, x + size, y, 0).texture(1, 0).color(r, g, b, a);
        }
    }

    private void updatePhysics(float timeMultiplier) {
        if (isDragging) {
            cachedSpeed = 0f;
            return;
        }

        float iconSize = getIconSize();
        float gravity = getGravity();
        float weight = getWeight();
        float friction = getFriction();
        float groundFriction = getGroundFriction();

        timeMultiplier = Math.min(timeMultiplier, 3.0f);

        float restThreshold = 0.5f;
        boolean onGround = posY >= screenHeight - iconSize - 0.1f;

        if (!onGround || Math.abs(velocityY) > restThreshold) {
            velocityY += gravity * weight * timeMultiplier;
        } else {
            velocityY = 0;
            posY = screenHeight - iconSize;
        }

        posX += velocityX * timeMultiplier;
        posY += velocityY * timeMultiplier;

        float frictionFactor = (float) Math.pow(friction, timeMultiplier);
        velocityX *= frictionFactor;
        velocityY *= frictionFactor;

        checkBoundaryCollisions();

        if (!uiRectangles.isEmpty()) {
            for (Rectangle rect : uiRectangles) {
                bounceFromRect(rect.min.x, rect.min.y, rect.max.x - rect.min.x, rect.max.y - rect.min.y);
            }
        }

        if (onGround && Math.abs(velocityY) < restThreshold) {
            float groundFrictionFactor = (float) Math.pow(groundFriction, timeMultiplier);
            velocityX *= groundFrictionFactor;
        }

        cachedSpeed = (float) Math.sqrt(velocityX * velocityX + velocityY * velocityY);
    }

    private void bounceFromRect(float rectX, float rectY, float rectWidth, float rectHeight) {
        float iconSize = getIconSize();
        float bounce = getBounce();
        float minBounceSpeed = 2.0f;

        if (posX + iconSize > rectX && posX < rectX + rectWidth &&
                posY + iconSize > rectY && posY < rectY + rectHeight) {

            float dxLeft = Math.abs(posX + iconSize - rectX);
            float dxRight = Math.abs(posX - (rectX + rectWidth));
            float dyTop = Math.abs(posY + iconSize - rectY);
            float dyBottom = Math.abs(posY - (rectY + rectHeight));

            float minDist = Math.min(Math.min(dxLeft, dxRight), Math.min(dyTop, dyBottom));

            if (minDist == dxLeft) {
                posX = rectX - iconSize;
                if (Math.abs(velocityX) > minBounceSpeed) {
                    playBounceSound();
                    spawnBounceParticles(posX, posY);
                }
                velocityX *= -bounce;
            } else if (minDist == dxRight) {
                posX = rectX + rectWidth;
                if (Math.abs(velocityX) > minBounceSpeed) {
                    playBounceSound();
                    spawnBounceParticles(posX, posY);
                }
                velocityX *= -bounce;
            } else if (minDist == dyTop) {
                posY = rectY - iconSize;
                if (Math.abs(velocityY) > minBounceSpeed) {
                    playBounceSound();
                    spawnBounceParticles(posX, posY);
                }
                velocityY *= -bounce;
            } else if (minDist == dyBottom) {
                posY = rectY + rectHeight;
                if (Math.abs(velocityY) > minBounceSpeed) {
                    playBounceSound();
                    spawnBounceParticles(posX, posY);
                }
                velocityY *= -bounce;
            }
        }
    }

    private void checkBoundaryCollisions() {
        float iconSize = getIconSize();
        float bounce = getBounce();
        float restThreshold = 0.5f;
        float minBounceSpeed = 2.0f;

        if (posX <= 0) {
            posX = 0;
            if (Math.abs(velocityX) > minBounceSpeed) {
                playBounceSound();
                spawnBounceParticles(posX, posY);
            }
            velocityX = Math.abs(velocityX) * bounce;
        } else if (posX >= screenWidth - iconSize) {
            posX = screenWidth - iconSize;
            if (Math.abs(velocityX) > minBounceSpeed) {
                playBounceSound();
                spawnBounceParticles(posX, posY);
            }
            velocityX = -Math.abs(velocityX) * bounce;
        }

        if (posY <= 0) {
            posY = 0;
            if (Math.abs(velocityY) > minBounceSpeed) {
                playBounceSound();
                spawnBounceParticles(posX, posY);
            }
            velocityY = Math.abs(velocityY) * bounce;
        } else if (posY >= screenHeight - iconSize) {
            posY = screenHeight - iconSize;
            if (Math.abs(velocityY) < restThreshold) {
                velocityY = 0;
            } else {
                if (Math.abs(velocityY) > minBounceSpeed) {
                    playBounceSound();
                    spawnBounceParticles(posX, posY);
                }
                velocityY = -Math.abs(velocityY) * bounce;
            }
        }
    }

    private void playBounceSound() {
        if (!cachedSettings.moduleEnabled) return;

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastBounceSoundTime < BOUNCE_SOUND_COOLDOWN) {
            return;
        }

        Trinket module = Trinket.getInstance();
        if (module == null) return;

        float baseVolume = Math.min(cachedSpeed / 10f, 1.0f);
        float volumeMultiplier = module.getSoundVolume().getValue();
        float finalVolume = baseVolume * volumeMultiplier;

        if (finalVolume > 0.05f) {
            float pitch = 0.8f + (float) Math.random() * 0.4f;

            net.minecraft.sound.SoundEvent sound = getSelectedSound(module);
            SoundManager.playSound(sound, finalVolume, pitch);

            lastBounceSoundTime = currentTime;
        }
    }

    private net.minecraft.sound.SoundEvent getSelectedSound(Trinket module) {
        String soundType = module.getSoundType().getSelected();
        return switch (soundType) {
            case "8Bit" -> SoundManager.TRINKET_8BIT;
            case "Glass" -> SoundManager.TRINKET_GLASS;
            case "DrumBass" -> SoundManager.TRINKET_DRUM_BASS;
            case "AimBooster" -> SoundManager.TRINKET_AIMBOOSTER;
            case "Plastic" -> SoundManager.TRINKET_PLASTIC;
            case "Blip" -> SoundManager.TRINKET_BLIP;
            case "Pop" -> SoundManager.TRINKET_POP;
            default -> SoundManager.TRINKET_HIT;
        };
    }

    private void saveCurrentFrame() {
        long currentTime = System.currentTimeMillis();

        if (currentTime - lastTrailSaveTime >= TRAIL_SAVE_INTERVAL) {
            trailFrames.addFirst(new TrailFrame(posX, posY, currentTime));
            lastTrailSaveTime = currentTime;
        }

        long maxAge = (long) (getTrailLength() * TRAIL_SAVE_INTERVAL);
        while (!trailFrames.isEmpty() && currentTime - trailFrames.getLast().timestamp > maxAge) {
            trailFrames.removeLast();
        }
    }

    public void handleMouseClick(int mouseX, int mouseY, int button) {
        if (button == 0) {
            float iconSize = getIconSize();
            if (mouseX >= posX && mouseX <= posX + iconSize &&
                    mouseY >= posY && mouseY <= posY + iconSize) {
                startDrag(mouseX, mouseY);
            }
        }
    }

    public void handleMouseRelease(int mouseX, int mouseY, int button) {
        if (button == 0) {
            endDrag();
        }
    }

    public void handleMouseDrag(int mouseX, int mouseY) {
        if (isDragging) {
            updateDrag(mouseX, mouseY);
        }
    }

    private void startDrag(int mouseX, int mouseY) {
        isDragging = true;
        velocityX = 0;
        velocityY = 0;
        dragOffsetX = mouseX - posX;
        dragOffsetY = mouseY - posY;
        positionHistory.clear();
    }

    private void updateDrag(int mouseX, int mouseY) {
        float iconSize = getIconSize();
        float newX = mouseX - dragOffsetX;
        float newY = mouseY - dragOffsetY;

        posX = Math.max(0, Math.min(screenWidth - iconSize, newX));
        posY = Math.max(0, Math.min(screenHeight - iconSize, newY));

        positionHistory.add(new PositionRecord(posX, posY, System.currentTimeMillis()));

        if (positionHistory.size() > 5) {
            positionHistory.removeFirst();
        }
    }

    private void endDrag() {
        if (!isDragging) return;
        isDragging = false;
        calculateThrowVelocity();
    }

    private void calculateThrowVelocity() {
        if (positionHistory.size() < 2) return;

        PositionRecord recent = positionHistory.getLast();
        PositionRecord older = positionHistory.getFirst();
        float timeDiff = (recent.time - older.time) / 16.67f;

        if (timeDiff > 0) {
            velocityX = (recent.x - older.x) / timeDiff * 1.2f;
            velocityY = (recent.y - older.y) / timeDiff * 1.2f;

            float maxSpeed = 25f;
            float speed = (float) Math.sqrt(velocityX * velocityX + velocityY * velocityY);
            if (speed > maxSpeed) {
                velocityX = (velocityX / speed) * maxSpeed;
                velocityY = (velocityY / speed) * maxSpeed;
            }
        }
    }

    public boolean isMouseOver(int mouseX, int mouseY) {
        float iconSize = getIconSize();
        return mouseX >= posX && mouseX <= posX + iconSize &&
                mouseY >= posY && mouseY <= posY + iconSize;
    }

    public void setUIRectangles(List<Rectangle> rectangles) {
        this.uiRectangles = rectangles;
    }

    public record Rectangle(Vec2f min, Vec2f max) {
    }

    private static class PositionRecord {
        float x, y;
        long time;

        PositionRecord(float x, float y, long time) {
            this.x = x;
            this.y = y;
            this.time = time;
        }
    }

    private static class TrailFrame {
        float x, y;
        long timestamp;

        TrailFrame(float x, float y, long timestamp) {
            this.x = x;
            this.y = y;
            this.timestamp = timestamp;
        }
    }

    private static class CachedSettings {
        float iconSize = 16;
        float gravity = 0.5f;
        float weight = 1.0f;
        float friction = 0.98f;
        float bounce = 0.7f;
        float groundFriction = 0.9f;
        float minSpeed = 0.5f;
        int trailLength = 15;
        boolean trailEnabled = false;
        float trailSizeModifier = 1.0f;
        int trailColor = 0xFFFFFFFF;
        Identifier iconTexture = Identifier.of("textures/trinket/atom.png");
        int iconColor = 0xFFFFFFFF;
        boolean moduleEnabled = false;
    }

    private void spawnBounceParticles(float bounceX, float bounceY) {
        Trinket module = Trinket.getInstance();
        if (module == null || !module.isEnabled() || !module.getEnableParticles().isValue()) {
            return;
        }

        int count = (int) module.getParticleCount().getValue();
        float size = module.getParticleSize().getValue();
        float lifetime = module.getParticleLifetime().getValue();
        float speedMultiplier = module.getParticleSpeed().getValue();
        float maxRadius = module.getParticleMaxRadius().getValue();

        int[] customColors = module.getCustomColors();

        java.util.List<String> selectedTypes = module.getParticleMode().getSelected();
        if (selectedTypes.isEmpty()) {
            return;
        }

        float iconSize = getIconSize();
        for (int i = 0; i < count; i++) {
            String randomType = selectedTypes.get((int) (Math.random() * selectedTypes.size()));
            TargetHudParticle.ParticleType type = TargetHudParticle.parseType(randomType);

            double angle = Math.random() * Math.PI * 2;
            double speed = (Math.random() * 2 + 1) * speedMultiplier;

            float motionX = (float) (Math.cos(angle) * speed);
            float motionY = (float) (Math.sin(angle) * speed);

            float spawnX = bounceX + iconSize / 2f;
            float spawnY = bounceY + iconSize / 2f;

            Color particleColor;
            if (module.getParticleColorMode().isSelected("Custom") && customColors != null && customColors.length > 0) {
                if (module.getParticleColorAnimation().isSelected("Vertex")) {
                    int colorIndex = i % customColors.length;
                    particleColor = new Color(customColors[colorIndex], true);
                } else {
                    long time = System.currentTimeMillis();
                    float phase = (time / 1000f + i * 0.1f) % 1.0f;
                    int colorIndex = (int)(phase * customColors.length);
                    particleColor = new Color(customColors[colorIndex], true);
                }
            } else {
                int colorInt = ColorUtil.getClientColor();
                particleColor = new Color(colorInt, true);
            }

            TargetHudParticle particle = new TargetHudParticle(
                    spawnX, spawnY,
                    motionX, motionY,
                    size,
                    particleColor,
                    type,
                    lifetime * 4,
                    speedMultiplier,
                    maxRadius,
                    "Fly"
            );

            particles.add(particle);
        }
    }

    private void updateAndRenderParticles(MatrixStack matrices, float delta) {
        particles.removeIf(TargetHudParticle::update);

        for (TargetHudParticle particle : particles) {
            particle.render(matrices, 0, 0, 1.0f);
        }

        ParticleBatchRenderer.renderBatches();
    }
}

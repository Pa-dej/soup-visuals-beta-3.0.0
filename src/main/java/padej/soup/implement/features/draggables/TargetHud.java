package padej.soup.implement.features.draggables;


import com.mojang.blaze3d.systems.RenderSystem;
import lombok.Getter;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.animation.implement.EaseInOutAnimation;
import padej.soup.api.system.animation.implement.LinearAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.entity.VisibleUtils;
import padej.soup.base.util.item.ItemUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.math.ProjectionUtil;
import padej.soup.base.util.other.StopWatch;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.base.util.render.TargetHudRenderer;
import padej.soup.core.Main;
import padej.soup.core.server.ServerLimitCfg;
import padej.soup.base.util.spatial.SpatialGrid2D;
import padej.soup.implement.features.draggables.particles.TargetHudParticle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector4d;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class TargetHud extends AbstractDraggable {
    private final Animation animation = new DecelerateAnimation().setMs(200).setValue(1);
    private final Animation healthAnimation = new DecelerateAnimation().setMs(150).setValue(1);
    @Getter
    private final StopWatch stopWatch = new StopWatch();
    private LivingEntity targetEntity;
    private LivingEntity lastTarget;
    private long lastTargetTime;
    private Item lastItem = Items.AIR;
    private float health;
    private float targetHealth;
    private float animatedHealth;

    private String lastAnimationType = "Decelerate";

    private final List<TargetHudParticle> particles = new ArrayList<>();
    private final List<TargetHudParticle> networkParticles = new ArrayList<>();
    private SpatialGrid2D<TargetHudParticle> spatialGrid;
    private boolean sentParticles = false;
    private int lastHurtTime = 0;

    public TargetHud() {
        super("TargetHud", 10, 40, 100, 36, true);
        health = 0;
        targetHealth = 0;
        animatedHealth = 0;
    }

    @Override
    public boolean visible() {
        return scaleAnimation.isDirection(Direction.FORWARDS);
    }

    private void updateScaleAnimation() {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();
        String currentType = hudModule.animationType.getSelected();
        int currentSpeed = (int) hudModule.animationSpeed.getValue();

        if (!currentType.equals(lastAnimationType) || scaleAnimation.getMs() != currentSpeed) {
            lastAnimationType = currentType;

            Direction currentDirection = scaleAnimation.isDirection(Direction.FORWARDS) ? Direction.FORWARDS : Direction.BACKWARDS;

            Animation newAnimation = switch (currentType) {
                case "Linear" -> new LinearAnimation();
                case "EaseInOut" -> new EaseInOutAnimation();
                default -> new DecelerateAnimation();
            };

            newAnimation.setMs(currentSpeed);
            newAnimation.setValue(1);
            newAnimation.setDirection(currentDirection);

            try {
                java.lang.reflect.Field field = AbstractDraggable.class.getDeclaredField("scaleAnimation");
                field.setAccessible(true);
                field.set(this, newAnimation);
            } catch (Exception ignored) {
            }
        }
    }

    public void renderParticlesAlways(DrawContext context) {
        if (!particles.isEmpty() || !networkParticles.isEmpty()) {
            MatrixStack matrices = context.getMatrices();
            renderParticlesIndependent(context);
            renderNetworkLinksIndependent(matrices);
        }
    }

    @Override
    public void drawDraggable(DrawContext context) {
        if (lastTarget != null && VisibleUtils.canBeTargeted(lastTarget)) {
            MatrixStack matrix = context.getMatrices();

            updateDimensionsForStyle();

            padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();
            float scale = hudModule.scale.getValue();

            matrix.push();

            if (hudModule.displayMode.getSelected().equals("3D")) {
                String anchor = hudModule.anchor.getSelected();
                Vector4d projection = ProjectionUtil.getVector4DForAnchor(lastTarget, anchor);

                if (projection != null && !ProjectionUtil.cantSee(projection)) {
                    double centerX = ProjectionUtil.centerX(projection);
                    double centerY = projection.y;

                    switch (anchor) {
                        case "HEAD" -> centerY -= getHeight() / 2f + 5;
                        case "BODY" -> {
                        }
                        case "FEET" -> centerY += getHeight() / 2f + 5;
                    }

                    double hudX = centerX + hudModule.xOffset.getValue();

                    matrix.translate(hudX, centerY, 0);
                } else {
                    matrix.pop();
                    return;
                }
            } else {
                matrix.translate(getX() + getWidth() / 2f, getY() + getHeight() / 2f, 0);
            }

            float animationValue = scaleAnimation.getOutput().floatValue();
            String animationMode = hudModule.animationMode.getSelected();

            float scaleMultiplier = 1.0f;
            if (animationMode.equals("Scale") || animationMode.equals("Both")) {
                scaleMultiplier = animationValue;
            }
            matrix.scale(scale * scaleMultiplier, scale * scaleMultiplier, 1);
            matrix.translate(-getWidth() / 2f, -getHeight() / 2f, 0);

            drawUsingItem(context, matrix);

            float alpha = 1.0f;
            if (animationMode.equals("Fade") || animationMode.equals("Both")) {
                alpha = animationValue;
            }

            if (lastTarget != null) {
                float currentHealth = health;
                if (targetHealth > 0) {
                    float healthProgress = healthAnimation.getOutput().floatValue();
                    animatedHealth = MathHelper.lerp(healthProgress, currentHealth, targetHealth);
                    animatedHealth = MathHelper.clamp(animatedHealth, 2, 61);

                    if (healthAnimation.isDone()) {
                        health = targetHealth;
                    }
                } else {
                    animatedHealth = currentHealth;
                }
            }

            MathUtil.setAlpha(alpha, () -> {
                switch (hudModule.style.getSelected()) {
                    case "Default" ->
                            TargetHudRenderer.renderStyleZenith(context, lastTarget, 0, 0, getWidth(), getHeight(), ServerLimitCfg.showHp(lastTarget) ? animatedHealth : 61);
                    case "Round" ->
                            TargetHudRenderer.renderStyleAres(context, lastTarget, 0, 0, getWidth(), getHeight(), ServerLimitCfg.showHp(lastTarget) ? animatedHealth : 61);
                }
            });

            matrix.pop();
        }
    }

    private void renderNetworkLinksIndependent(MatrixStack matrices) {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();

        if (networkParticles.size() < 2 || spatialGrid == null) {
            return;
        }

        matrices.push();

        if (hudModule.displayMode.getSelected().equals("3D") && lastTarget != null) {
            String anchor = hudModule.anchor.getSelected();
            Vector4d projection = ProjectionUtil.getVector4DForAnchor(lastTarget, anchor);

            if (projection != null && !ProjectionUtil.cantSee(projection)) {
                double centerX = ProjectionUtil.centerX(projection);
                double centerY = projection.y;

                switch (anchor) {
                    case "HEAD" -> centerY -= getHeight() / 2f + 5;
                    case "BODY" -> {
                    }
                    case "FEET" -> centerY += getHeight() / 2f + 5;
                }

                double hudX = centerX + hudModule.xOffset.getValue();
                matrices.translate(hudX, centerY, 0);

                float scale = hudModule.scale.getValue();
                matrices.scale(scale, scale, 1);
                matrices.translate(-getWidth() / 2f, -getHeight() / 2f, 0);

                renderNetworkLinksInternal(matrices);
            }
        } else {
            matrices.translate(getX() + getWidth() / 2f, getY() + getHeight() / 2f, 0);

            float scale = hudModule.scale.getValue();
            matrices.scale(scale, scale, 1);
            matrices.translate(-getWidth() / 2f, -getHeight() / 2f, 0);

            renderNetworkLinksInternal(matrices);
        }

        matrices.pop();
    }

    private void renderNetworkLinksInternal(MatrixStack matrices) {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();

        float maxLinkDistance = hudModule.linkDistance.getValue();
        int maxLinksPerNode = (int) hudModule.maxLinks.getValue();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_COLOR);

        org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
        net.minecraft.client.render.BufferBuilder bufferBuilder = net.minecraft.client.render.Tessellator.getInstance().begin(
                net.minecraft.client.render.VertexFormat.DrawMode.DEBUG_LINES,
                net.minecraft.client.render.VertexFormats.POSITION_COLOR
        );

        java.util.Set<ParticlePair2D> processedPairs = new java.util.HashSet<>();
        java.util.Map<TargetHudParticle, Integer> linkCounts = new java.util.HashMap<>();
        int lineCount = 0;

        for (TargetHudParticle p1 : networkParticles) {
            int p1LinkCount = linkCounts.getOrDefault(p1, 0);
            if (p1LinkCount >= maxLinksPerNode) continue;

            float posX1 = MathUtil.interpolate(p1.getPrevX(), p1.getX());
            float posY1 = MathUtil.interpolate(p1.getPrevY(), p1.getY());

            java.util.List<SpatialGrid2D.GridEntry2D<TargetHudParticle>> nearbyEntries =
                    spatialGrid.queryRadiusWithPositions(posX1, posY1, maxLinkDistance);

            nearbyEntries.sort((a, b) -> {
                float dx1 = a.getX() - posX1;
                float dy1 = a.getY() - posY1;
                float dist1 = dx1 * dx1 + dy1 * dy1;

                float dx2 = b.getX() - posX1;
                float dy2 = b.getY() - posY1;
                float dist2 = dx2 * dx2 + dy2 * dy2;

                return Float.compare(dist1, dist2);
            });

            for (SpatialGrid2D.GridEntry2D<TargetHudParticle> entry : nearbyEntries) {
                TargetHudParticle p2 = entry.getObject();

                if (p1 == p2) continue;

                int p2LinkCount = linkCounts.getOrDefault(p2, 0);
                if (p2LinkCount >= maxLinksPerNode) continue;

                ParticlePair2D pair = new ParticlePair2D(p1, p2);
                if (processedPairs.contains(pair)) continue;

                if (p1LinkCount >= maxLinksPerNode) break;

                float posX2 = entry.getX();
                float posY2 = entry.getY();

                float dx = posX2 - posX1;
                float dy = posY2 - posY1;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);

                if (dist < maxLinkDistance && dist > 0.01f) {
                    float lineAlpha = 1.0f - (dist / maxLinkDistance);

                    float particleAlpha1 = p1.getAlpha();
                    float particleAlpha2 = p2.getAlpha();
                    float alpha = Math.min(lineAlpha, Math.min(particleAlpha1, particleAlpha2));

                    int baseColor = ColorUtil.getClientColor();
                    int color = ColorUtil.multAlpha(baseColor, alpha);

                    int r = (color >> 16) & 0xFF;
                    int g = (color >> 8) & 0xFF;
                    int b = color & 0xFF;
                    int a = (int) (alpha * 255);

                    bufferBuilder.vertex(matrix, posX1, posY1, 0).color(r, g, b, a);
                    bufferBuilder.vertex(matrix, posX2, posY2, 0).color(r, g, b, a);
                    lineCount++;

                    processedPairs.add(pair);
                    linkCounts.put(p1, p1LinkCount + 1);
                    linkCounts.put(p2, p2LinkCount + 1);
                    p1LinkCount++;
                }
            }
        }

        if (lineCount > 0) {
            net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        }

        RenderSystem.disableBlend();
    }

    private record ParticlePair2D(TargetHudParticle p1, TargetHudParticle p2) {
        private ParticlePair2D(TargetHudParticle p1, TargetHudParticle p2) {
            if (System.identityHashCode(p1) < System.identityHashCode(p2)) {
                this.p1 = p1;
                this.p2 = p2;
            } else {
                this.p1 = p2;
                this.p2 = p1;
            }
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ParticlePair2D that = (ParticlePair2D) o;
            return p1 == that.p1 && p2 == that.p2;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(p1) + System.identityHashCode(p2);
        }
    }

    private void renderParticlesIndependent(DrawContext context) {
        if (particles.isEmpty()) {
            return;
        }

        MatrixStack matrices = context.getMatrices();
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();

        matrices.push();

        if (hudModule.displayMode.getSelected().equals("3D") && lastTarget != null) {
            String anchor = hudModule.anchor.getSelected();
            Vector4d projection = ProjectionUtil.getVector4DForAnchor(lastTarget, anchor);

            if (projection != null && !ProjectionUtil.cantSee(projection)) {
                double centerX = ProjectionUtil.centerX(projection);
                double centerY = projection.y;

                switch (anchor) {
                    case "HEAD" -> centerY -= getHeight() / 2f + 5;
                    case "BODY" -> {
                    }
                    case "FEET" -> centerY += getHeight() / 2f + 5;
                }

                double hudX = centerX + hudModule.xOffset.getValue();
                matrices.translate(hudX, centerY, 0);

                float scale = hudModule.scale.getValue();
                matrices.scale(scale, scale, 1);
                matrices.translate(-getWidth() / 2f, -getHeight() / 2f, 0);

                renderParticlesInternal(matrices);
            }
        } else {
            matrices.translate(getX() + getWidth() / 2f, getY() + getHeight() / 2f, 0);

            float scale = hudModule.scale.getValue();
            matrices.scale(scale, scale, 1);
            matrices.translate(-getWidth() / 2f, -getHeight() / 2f, 0);

            renderParticlesInternal(matrices);
        }

        matrices.pop();
    }

    private void renderParticlesInternal(MatrixStack matrices) {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();

        float depthFactor = 1.0f;
        if (hudModule.displayMode.getSelected().equals("3D") && lastTarget != null) {
            String anchor = hudModule.anchor.getSelected();
            Vector4d projection = ProjectionUtil.getVector4DForAnchor(lastTarget, anchor);
            if (projection != null) {
                depthFactor = MathHelper.clamp(1.0f - (float) projection.z / 10.0f, 0.1f, 1.0f);
            }
        }

        java.util.Map<net.minecraft.util.Identifier, java.util.List<ParticleRenderData>> texturedBatches = new java.util.HashMap<>();
        java.util.List<ParticleRenderData> bloomParticles = new java.util.ArrayList<>();

        for (TargetHudParticle particle : particles) {
            if (particle.getAlpha() <= 0.01f) continue;

            if (particle.isNetworkParticle()) continue;

            float interpolatedX = MathUtil.interpolate(particle.getPrevX(), particle.getX());
            float interpolatedY = MathUtil.interpolate(particle.getPrevY(), particle.getY());
            float finalScale = hudModule.particleSize.getValue() * depthFactor;

            ParticleRenderData data = new ParticleRenderData(
                    particle, interpolatedX, interpolatedY, finalScale
            );

            if (particle.getType() == TargetHudParticle.ParticleType.CUBE ||
                    particle.getType() == TargetHudParticle.ParticleType.PYRAMID) {
                bloomParticles.add(data);
                particle.render(matrices, 0, 0, depthFactor);
            } else {
                net.minecraft.util.Identifier texture = particle.getTextureForType();
                if (texture != null) {
                    texturedBatches.computeIfAbsent(texture, k -> new java.util.ArrayList<>()).add(data);
                }
            }
        }

        renderTexturedBatches(matrices, texturedBatches);

        ParticleBatchRenderer.renderBatches();
    }

    private void renderTexturedBatches(MatrixStack matrices,
                                       java.util.Map<net.minecraft.util.Identifier, java.util.List<ParticleRenderData>> batches) {
        if (batches.isEmpty()) return;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(
                org.lwjgl.opengl.GL11.GL_SRC_ALPHA,
                org.lwjgl.opengl.GL11.GL_ONE
        );
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_TEX_COLOR);

        for (java.util.Map.Entry<net.minecraft.util.Identifier, java.util.List<ParticleRenderData>> entry : batches.entrySet()) {
            net.minecraft.util.Identifier texture = entry.getKey();
            java.util.List<ParticleRenderData> batchData = entry.getValue();

            RenderSystem.setShaderTexture(0, texture);

            net.minecraft.client.render.BufferBuilder bufferBuilder = net.minecraft.client.render.Tessellator.getInstance().begin(
                    net.minecraft.client.render.VertexFormat.DrawMode.QUADS,
                    net.minecraft.client.render.VertexFormats.POSITION_TEXTURE_COLOR
            );

            for (ParticleRenderData data : batchData) {
                matrices.push();

                matrices.translate(data.x, data.y, 0);

                matrices.scale(data.scale, data.scale, data.scale);

                float interpolatedRotation = MathUtil.interpolate(data.particle.getPrevRotation(), data.particle.getRotation());
                matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(interpolatedRotation));

                int r = data.particle.getColor().getRed();
                int g = data.particle.getColor().getGreen();
                int b = data.particle.getColor().getBlue();
                int a = (int) (data.particle.getAlpha() * 255);

                float halfSize = 0.5f;
                org.joml.Matrix4f matrix = matrices.peek().getPositionMatrix();
                bufferBuilder.vertex(matrix, -halfSize, halfSize, 0).texture(0, 1).color(r, g, b, a);
                bufferBuilder.vertex(matrix, halfSize, halfSize, 0).texture(1, 1).color(r, g, b, a);
                bufferBuilder.vertex(matrix, halfSize, -halfSize, 0).texture(1, 0).color(r, g, b, a);
                bufferBuilder.vertex(matrix, -halfSize, -halfSize, 0).texture(0, 0).color(r, g, b, a);

                matrices.pop();
            }

            net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        }

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private record ParticleRenderData(TargetHudParticle particle, float x, float y, float scale) {
    }

    private void updateParticles() {

        particles.removeIf(particle -> {
            boolean isDead = particle.update();

            if (isDead && particle.isNetworkParticle()) {
                networkParticles.remove(particle);
                if (spatialGrid != null) {
                    spatialGrid.remove(particle, particle.getX(), particle.getY());
                }
            }

            return isDead;
        });

        if (spatialGrid != null && !networkParticles.isEmpty()) {
            for (TargetHudParticle particle : networkParticles) {
                spatialGrid.update(particle, particle.getX(), particle.getY(),
                        particle.getX(), particle.getY());
            }
        }
    }

    private String getRandomMode() {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();
        java.util.List<String> selected = hudModule.particleMode.getSelected();
        if (selected.isEmpty()) return "Stars";
        return selected.get((int) (Math.random() * selected.size()));
    }

    private void spawnParticlesOnHurt() {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();

        if (!hudModule.particles.isValue() || lastTarget == null) {
            return;
        }

        int count = (int) hudModule.particleCount.getValue();
        float size = hudModule.particleSize.getValue();
        float speed = hudModule.particleSpeed.getValue();
        float lifetime = hudModule.particleLifetime.getValue();

        int[] customColors = hudModule.getCustomColors();

        double spawnX, spawnY;

        if (hudModule.particleSpawnLoc.isSelected("HP Bar")) {
            float currentHealth = animatedHealth;

            spawnX = switch (hudModule.style.getSelected()) {
                case "Default" -> 34 + currentHealth;
                case "Round" -> {
                    float widthHp = 68;
                    float healthBarWidth = currentHealth * widthHp / 61f;
                    yield 48 + healthBarWidth;
                }
                default -> 34 + currentHealth;
            };

            spawnY = switch (hudModule.style.getSelected()) {
                case "Default" -> 27 + 1;
                case "Round" -> 32 + 4.5;
                default -> 28;
            };
        } else {
            spawnX = switch (hudModule.style.getSelected()) {
                case "Default" -> 15;
                case "Round" -> 23;
                default -> 15;
            };
            spawnY = switch (hudModule.style.getSelected()) {
                case "Default" -> 18;
                case "Round" -> 23;
                default -> 18;
            };
        }

        for (int i = 0; i < count; i++) {
            String randomMode = getRandomMode();
            TargetHudParticle.ParticleType type = TargetHudParticle.parseType(randomMode);

            double motionX = (Math.random() * 2 - 1) * speed;
            double motionY = (Math.random() * 2 - 1) * speed;

            Color particleColor;
            if (hudModule.particleColorMode.isSelected("Custom") && customColors != null && customColors.length > 0) {
                if (hudModule.particleColorAnimation.isSelected("Vertex")) {
                    int colorIndex = i % customColors.length;
                    particleColor = new Color(customColors[colorIndex], true);
                } else {
                    long time = System.currentTimeMillis();
                    float phase = (time / 1000f + i * 0.1f) % 1.0f;
                    int colorIndex = (int)(phase * customColors.length);
                    particleColor = new Color(customColors[colorIndex], true);
                }
            } else {
                Color color1 = new Color(ColorUtil.getClientColor());
                Color color2 = new Color(ColorUtil.getClientColor(200));
                double colorMix = (Math.sin(System.currentTimeMillis() * 0.001 + i) + 1) * 0.5;
                particleColor = mixColors(color1, color2, colorMix);
            }

            TargetHudParticle particle = new TargetHudParticle(
                    (float) spawnX,
                    (float) spawnY,
                    (float) motionX,
                    (float) motionY,
                    size,
                    particleColor,
                    type,
                    lifetime,
                    hudModule.particleSpeed.getValue(),
                    hudModule.particleMaxRadius.getValue(),
                    "Fly"
            );

            particles.add(particle);

            if (type == TargetHudParticle.ParticleType.NETWORK2D) {
                if (spatialGrid == null) {
                    spatialGrid = new SpatialGrid2D<>(hudModule.linkDistance.getValue());
                }
                networkParticles.add(particle);
                spatialGrid.insert(particle, particle.getX(), particle.getY());
            }
        }
    }

    private Color mixColors(Color c1, Color c2, double percent) {
        double inverse = 1.0 - percent;
        int r = (int) (c1.getRed() * percent + c2.getRed() * inverse);
        int g = (int) (c1.getGreen() * percent + c2.getGreen() * inverse);
        int b = (int) (c1.getBlue() * percent + c2.getBlue() * inverse);
        return new Color(r, g, b);
    }

    @Override
    public void tick() {
        super.tick();

        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();

        updateScaleAnimation();

        updateParticles();

        LivingEntity previousTarget = targetEntity;

        if (mc.crosshairTarget instanceof EntityHitResult entityHit) {
            if (entityHit.getEntity() instanceof PlayerEntity player && !player.isDead() && player.isAlive()) {
                if (VisibleUtils.canBeTargeted(player)) {
                    targetEntity = player;
                } else {
                    targetEntity = null;
                }
            } else {
                targetEntity = null;
            }
        } else {
            targetEntity = null;
        }

        if (targetEntity != null && (targetEntity.isDead() || !targetEntity.isAlive())) {
            targetEntity = null;
            if (previousTarget != null) {
                lastTargetTime = System.currentTimeMillis();
            }
        }

        if (previousTarget != null && targetEntity == null) {
            lastTargetTime = System.currentTimeMillis();
        }

        LivingEntity displayTarget = getDisplayTarget();

        if (displayTarget != null) {
            lastTarget = displayTarget;

            if (hudModule.isEnabled() && ServerLimitCfg.showHp(displayTarget)) {
                int currentHurtTime = displayTarget.hurtTime;
                if (currentHurtTime == 9 && !sentParticles && currentHurtTime != lastHurtTime) {
                    spawnParticlesOnHurt();
                    sentParticles = true;
                }
                if (currentHurtTime == 8) {
                    sentParticles = false;
                }
                lastHurtTime = currentHurtTime;
            }

            float hp = PlayerIntersectionUtil.getHealth(displayTarget);
            float widthHp = 61;

            float newTargetHealth = hp / displayTarget.getMaxHealth() * widthHp;

            if (health == 0 || Math.abs(targetHealth - newTargetHealth) > 0.1f) {
                if (health == 0) {
                    health = newTargetHealth;
                    targetHealth = newTargetHealth;
                    animatedHealth = newTargetHealth;
                } else {
                    targetHealth = newTargetHealth;
                    healthAnimation.reset();
                    healthAnimation.setDirection(Direction.FORWARDS);
                }
            }
        }

        if (mc.currentScreen != null &&
                mc.player != null &&
                mc.player.isAlive() &&
                PlayerIntersectionUtil.isChat(mc.currentScreen)) {
            lastTarget = mc.player;
            startAnimation();
        } else {
            boolean shouldShow = displayTarget != null;

            if (shouldShow && !VisibleUtils.canBeTargeted(displayTarget)) {
                shouldShow = false;
            }

            if (shouldShow && hudModule.displayMode.getSelected().equals("3D")) {
                shouldShow = ProjectionUtil.canSeeEntity(displayTarget);
            }

            if (shouldShow) {
                startAnimation();
            } else {
                stopAnimation();
            }
        }
    }

    private void drawUsingItem(DrawContext context, MatrixStack matrix) {
        if (lastTarget == null || !ServerLimitCfg.showItemUsingProgress()) {
            return;
        }

        animation.setDirection(lastTarget.isUsingItem() ? Direction.FORWARDS : Direction.BACKWARDS);
        if (!lastTarget.getActiveItem().isEmpty() && lastTarget.getActiveItem().getCount() != 0) {
            lastItem = lastTarget.getActiveItem().getItem();
        }

        if (!animation.isFinished(Direction.BACKWARDS) && !lastItem.equals(Items.AIR)) {
            int size = 24;
            float anim = animation.getOutput().floatValue();
            float progress = (lastTarget.getItemUseTime() + tickCounter.getTickDelta(false)) / ItemUtil.maxUseTick(lastItem) * 360;

            float x = -(size + 5) * anim;
            float y = 6;

            ScissorManager scissorManager = Main.getInstance().getScissorManager();
            scissorManager.push(matrix.peek().getPositionMatrix(), -50, 0, 50, getHeight());
            MathUtil.setAlpha(anim, () -> {
                blur.render(ShapeProperties.create(matrix, x, y, size, size).round(12).softness(1)
                        .thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());

                arc.render(ShapeProperties.create(matrix, x, y, size, size).round(0.4F).thickness(0.2f).end(progress)
                        .color(ColorUtil.fade(0), ColorUtil.fade(200), ColorUtil.fade(0), ColorUtil.fade(200)).build());

                Render2DUtil.defaultDrawStack(context, lastItem.getDefaultStack(), x + 3, y + 3, false, false, 1);
            });
            scissorManager.pop();
        }
    }

    private void updateDimensionsForStyle() {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();
        String selectedStyle = hudModule.style.getSelected();

        switch (selectedStyle) {
            case "Default" -> {
                setWidth(100);
                setHeight(36);
            }
            case "Round" -> {
                setWidth(120);
                setHeight(46);
            }
        }
    }

    private LivingEntity getDisplayTarget() {
        if (targetEntity != null) {
            return targetEntity;
        }

        if (lastTarget != null) {
            padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();
            long currentTime = System.currentTimeMillis();
            long liveTimeMs = (long) (hudModule.liveTime.getValue() * 1000);

            if (hudModule.liveTime.getValue() == 0) {
                return null;
            }

            if ((currentTime - lastTargetTime) < liveTimeMs) {
                if (lastTarget.isDead() || !lastTarget.isAlive()) {
                    return null;
                }
                return lastTarget;
            }
        }

        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        padej.soup.implement.features.modules.hud.TargetHud hudModule = padej.soup.implement.features.modules.hud.TargetHud.getInstance();
        float scale = hudModule.scale.getValue();

        float scaledWidth = getWidth() * scale;
        float scaledHeight = getHeight() * scale;

        float scaledX = getX() + (getWidth() - scaledWidth) / 2f;
        float scaledY = getY() + (getHeight() - scaledHeight) / 2f;

        if (MathUtil.isHovered(mouseX, mouseY, scaledX, scaledY, scaledWidth, scaledHeight) && button == 0 && isCanDrag()) {
            setDragging(true);
            setDragX(getX() - (int) mouseX);
            setDragY(getY() - (int) mouseY);
            return true;
        }
        return false;
    }
}

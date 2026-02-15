package padej.soup.implement.features.modules.particles;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.IParticleModule;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.math.ProjectionUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.particle.ParticleColorUtil;
import padej.soup.base.util.particle.ParticleUpdateExecutor;
import padej.soup.base.util.spatial.SpatialGrid3D;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.particles.types.FireFlyParticle;
import padej.soup.implement.features.modules.particles.types.WorldParticle;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AmbientParticles extends Module implements IParticleModule {

    public static AmbientParticles getInstance() {
        return Instance.get(AmbientParticles.class);
    }

    final SelectSetting colorMode = new SelectSetting("setting.ambientparticles.colormode.name", "setting.ambientparticles.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    final SelectSetting customColorsCount = new SelectSetting("setting.ambientparticles.colorcount.name", "setting.ambientparticles.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    final MultiColorSetting customColors = new MultiColorSetting("setting.ambientparticles.gradientcolors.name", "setting.ambientparticles.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    final SelectSetting colorAnimation = new SelectSetting("setting.ambientparticles.coloranimation.name", "setting.ambientparticles.coloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    final MultiSelectSetting mode = new MultiSelectSetting("setting.ambientparticles.mode.name", "setting.ambientparticles.mode.desc")
            .value("Stars", "Hearts", "Bloom", "Glyph", "Things", "Blink", "Coron", "Dollar", "Flame", "Geometric", "Snowflake", "Logo", "Virus", "SoupAPI Old", "Sword", "Firefly", "Network", "Cube", "Pyramid")
            .selected("Stars");
    final MultiSelectSetting physics = new MultiSelectSetting("setting.ambientparticles.physics.name", "setting.ambientparticles.physics.desc")
            .value("Fall", "Fly", "Emerge")
            .selected("Fly");

    final ValueSetting regularCount = new ValueSetting("setting.ambientparticles.regularcount.name", "setting.ambientparticles.regularcount.desc")
            .setValue(100).range(20, 500);
    final ValueSetting regularScale = new ValueSetting("setting.ambientparticles.regularscale.name", "setting.ambientparticles.regularscale.desc")
            .setValue(2.5f).range(0.1f, 15f);

    final ValueSetting fireflyCount = new ValueSetting("setting.ambientparticles.fireflycount.name", "setting.ambientparticles.fireflycount.desc")
            .setValue(30).range(10, 100);
    final ValueSetting fireflyScale = new ValueSetting("setting.ambientparticles.fireflyscale.name", "setting.ambientparticles.fireflyscale.desc")
            .setValue(1f).range(0.3f, 3f);
    final ValueSetting fireflyTrailLength = new ValueSetting("setting.ambientparticles.firefly.traillength.name", "setting.ambientparticles.firefly.traillength.desc")
            .setValue(20).range(5, 60);

    final ValueSetting geometricsCount = new ValueSetting("setting.ambientparticles.geometricscount.name", "setting.ambientparticles.geometricscount.desc")
            .setValue(50).range(10, 200);
    final ValueSetting geometricsScale = new ValueSetting("setting.ambientparticles.geometricsscale.name", "setting.ambientparticles.geometricsscale.desc")
            .setValue(2f).range(0.5f, 15f);

    final ValueSetting linkDistance = new ValueSetting("setting.ambientparticles.linkdistance.name", "setting.ambientparticles.linkdistance.desc")
            .setValue(5).range(2, 8);
    final ValueSetting maxLinksPerParticle = new ValueSetting("setting.ambientparticles.maxlinks.name", "setting.ambientparticles.maxlinks.desc")
            .setValue(5).range(1, 10);

    final ValueSetting spawnRadius = new ValueSetting("setting.ambientparticles.spawnradius.name", "setting.ambientparticles.spawnradius.desc")
            .setValue(25).range(10, 40);
    final ValueSetting spawnHeight = new ValueSetting("setting.ambientparticles.spawnheight.name", "setting.ambientparticles.spawnheight.desc")
            .setValue(4).range(2, 20);

    final CopyOnWriteArrayList<WorldParticle> particles = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<WorldParticle> networkParticles = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<WorldParticle> geometricsParticles = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<FireFlyParticle> fireflyParticles = new CopyOnWriteArrayList<>();
    SpatialGrid3D<WorldParticle> spatialGrid = null;

    public AmbientParticles() {
        super("module.ambientparticles.name", ModuleCategory.PARTICLES);
        GroupSetting colorGroup = new GroupSetting("group.ambientparticles.colors.name", "group.ambientparticles.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting appearanceGroup = new GroupSetting("group.ambientparticles.appearance.name", "group.ambientparticles.appearance.desc", false)
                .settings(mode, physics);
        GroupSetting regularGroup = new GroupSetting("group.ambientparticles.regular.name", "group.ambientparticles.regular.desc", false)
                .settings(regularCount, regularScale)
                .visible(() -> mode.getSelected().stream().anyMatch(m ->
                    m.equals("Stars") || m.equals("Hearts") || m.equals("Bloom") || m.equals("Glyph") ||
                    m.equals("Things") || m.equals("Blink") || m.equals("Coron") || m.equals("Dollar") ||
                    m.equals("Flame") || m.equals("Geometric") || m.equals("Snowflake") || m.equals("Logo") || m.equals("Virus") ||
                    m.equals("SoupAPI Old") || m.equals("Sword") || m.equals("Network")));
        GroupSetting fireflyGroup = new GroupSetting("group.ambientparticles.firefly.name", "group.ambientparticles.firefly.desc", false)
                .settings(fireflyCount, fireflyScale, fireflyTrailLength)
                .visible(() -> mode.getSelected().contains("Firefly"));
        GroupSetting geometricsGroup = new GroupSetting("group.ambientparticles.geometrics.name", "group.ambientparticles.geometrics.desc", false)
                .settings(geometricsCount, geometricsScale)
                .visible(() -> mode.getSelected().contains("Cube") || mode.getSelected().contains("Pyramid"));
        GroupSetting networkGroup = new GroupSetting("group.ambientparticles.network.name", "group.ambientparticles.network.desc", false)
                .settings(linkDistance, maxLinksPerParticle)
                .visible(() -> mode.getSelected().contains("Network"));
        GroupSetting spawnGroup = new GroupSetting("group.ambientparticles.spawn.name", "group.ambientparticles.spawn.desc", false)
                .settings(spawnRadius, spawnHeight);
        setup(colorGroup, appearanceGroup, regularGroup, fireflyGroup, geometricsGroup, networkGroup, spawnGroup);
    }

    @Override
    public SelectSetting getColorMode() {
        return colorMode;
    }

    @Override
    public SelectSetting getColorAnimation() {
        return colorAnimation;
    }

    @Override
    public int[] getCustomColors() {
        if (!colorMode.isSelected("Custom")) {
            return null;
        }

        return switch (customColorsCount.getSelected()) {
            case "Solo" -> new int[]{customColors.getColor1().getColor()};
            case "Duo" -> new int[]{customColors.getColor1().getColor(), customColors.getColor2().getColor()};
            case "Triple" ->
                    new int[]{customColors.getColor1().getColor(), customColors.getColor2().getColor(), customColors.getColor3().getColor()};
            case "Quartet" -> customColors.getColorValues();
            default -> null;
        };
    }

    private String getRandomMode() {
        List<String> selected = mode.getSelected().stream()
                .filter(m -> !m.equals("Firefly") && !m.equals("Cube") && !m.equals("Pyramid"))
                .toList();
        if (selected.isEmpty()) return null;
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    private String getRandomGeometricMode() {
        List<String> selected = mode.getSelected().stream()
                .filter(m -> m.equals("Cube") || m.equals("Pyramid"))
                .toList();
        if (selected.isEmpty()) return "Cube";
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    private String getRandomPhysics() {
        List<String> selected = physics.getSelected();
        if (selected.isEmpty()) return "Fall";
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (mc.player == null || mc.world == null) return;

        long currentTime = System.currentTimeMillis();

        if (mode.isSelected("Firefly")) {
            fireflyParticles.removeIf(firefly -> firefly.tick(this::isFireflyVisible));
        } else {
            fireflyParticles.clear();
        }

        List<WorldParticle> toRemove = ParticleUpdateExecutor.updateParticles(particles, currentTime, this::isParticleVisible);

        for (WorldParticle particle : toRemove) {
            particles.remove(particle);
            if (particle.getParticleMode().equals("Network")) {
                if (spatialGrid != null) {
                    spatialGrid.remove(particle, particle.getX(), particle.getY(), particle.getZ());
                }
                networkParticles.remove(particle);
            }
        }

        List<WorldParticle> geometricsToRemove = ParticleUpdateExecutor.updateParticles(geometricsParticles, currentTime, this::isParticleVisible);
        geometricsParticles.removeAll(geometricsToRemove);

        if (spatialGrid != null && !networkParticles.isEmpty()) {
            for (WorldParticle particle : networkParticles) {
                spatialGrid.update(particle, particle.getPx(), particle.getPy(), particle.getPz(),
                        particle.getX(), particle.getY(), particle.getZ());
            }
        }

        List<String> selectedModes = mode.getSelected();
        List<String> selectedPhysics = physics.getSelected();

        if (!selectedModes.isEmpty() && !selectedPhysics.isEmpty()) {
            boolean hasRegularParticles = selectedModes.stream()
                    .anyMatch(m -> !m.equals("Firefly") && !m.equals("Cube") && !m.equals("Pyramid"));

            if (hasRegularParticles) {
                int currentRegularCount = particles.size();
                int targetRegularCount = (int) regularCount.getValue();
                for (int i = currentRegularCount; i < targetRegularCount; i++) {
                    spawnParticle(currentTime);
                }
            } else {
                particles.clear();
                networkParticles.clear();
                if (spatialGrid != null) {
                    spatialGrid = null;
                }
            }

            if (selectedModes.contains("Cube") || selectedModes.contains("Pyramid")) {
                int currentGeometricsCount = geometricsParticles.size();
                int targetGeometricsCount = (int) geometricsCount.getValue();
                for (int i = currentGeometricsCount; i < targetGeometricsCount; i++) {
                    spawnGeometric(currentTime);
                }
            } else {
                geometricsParticles.clear();
            }

            if (selectedModes.contains("Firefly")) {
                int currentFireflyCount = fireflyParticles.size();
                int targetFireflyCount = (int) fireflyCount.getValue();
                for (int i = currentFireflyCount; i < targetFireflyCount; i++) {
                    spawnFirefly();
                }
            }
        } else {
            particles.clear();
            geometricsParticles.clear();
            fireflyParticles.clear();
            networkParticles.clear();
            if (spatialGrid != null) {
                spatialGrid = null;
            }
        }
    }

    private void spawnFirefly() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        float radius = spawnRadius.getValue();
        float height = spawnHeight.getValue();
        float x = (float) (mc.player.getX() + (random.nextDouble() * 2 - 1) * radius);
        float y = (float) (mc.player.getY() + 2 + random.nextDouble() * (height - 2));
        float z = (float) (mc.player.getZ() + (random.nextDouble() * 2 - 1) * radius);

        int colorInt;
        int[] customColorsArray = null;

        if (colorMode.isSelected("Sync")) {
            colorInt = ColorUtil.getClientColor();
        } else {
            customColorsArray = getCustomColors();
            colorInt = customColorsArray != null && customColorsArray.length > 0 ? customColorsArray[0] : 0xFFFFFF00;
        }

        FireFlyParticle firefly = new FireFlyParticle(
                x, y, z,
                new Color(colorInt),
                customColorsArray,
                fireflyScale.getValue(),
                (int) fireflyTrailLength.getValue()
        );

        fireflyParticles.add(firefly);
    }

    private void spawnGeometric(long currentTime) {
        String selectedMode = getRandomGeometricMode();
        String selectedPhysics = getRandomPhysics();

        boolean emerge = selectedPhysics.equals("Emerge");

        ThreadLocalRandom random = ThreadLocalRandom.current();
        float radius = spawnRadius.getValue();
        float height = spawnHeight.getValue();
        float x = (float) (mc.player.getX() + (random.nextDouble() * 2 - 1) * radius);
        float y;
        if (emerge) {
            y = (float) (mc.player.getY() - 1 - random.nextDouble() * 2);
        } else {
            y = (float) (mc.player.getY() + 2 + random.nextDouble() * (height - 2));
        }
        float z = (float) (mc.player.getZ() + (random.nextDouble() * 2 - 1) * radius);

        int colorInt;
        if (colorMode.isSelected("Sync")) {
            colorInt = ColorUtil.getClientColor();
        } else {
            int[] colors = getCustomColors();
            colorInt = colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF;
        }

        WorldParticle particle = new WorldParticle(
                x, y, z,
                new Color(colorInt),
                (float) (random.nextDouble() * 180),
                (float) (random.nextDouble() * 5 + 5),
                0,
                selectedMode,
                selectedPhysics,
                null,
                0,
                geometricsScale.getValue(),
                0,
                this
        );

        geometricsParticles.add(particle);
    }

    private void spawnParticle(long currentTime) {
        String selectedMode = getRandomMode();
        if (selectedMode == null) return;

        String selectedPhysics = selectedMode.equals("Network") ? "Fly" : getRandomPhysics();

        boolean drop = selectedPhysics.equals("Fall");
        boolean emerge = selectedPhysics.equals("Emerge");

        ThreadLocalRandom random = ThreadLocalRandom.current();
        float radius = spawnRadius.getValue();
        float height = spawnHeight.getValue();
        float x = (float) (mc.player.getX() + (random.nextDouble() * 2 - 1) * radius);
        float y;
        if (emerge) {
            y = (float) (mc.player.getY() - 1 - random.nextDouble() * 2);
        } else {
            y = (float) (mc.player.getY() + 2 + random.nextDouble() * (height - 2));
        }
        float z = (float) (mc.player.getZ() + (random.nextDouble() * 2 - 1) * radius);

        int colorInt;
        if (colorMode.isSelected("Sync")) {
            colorInt = ColorUtil.getClientColor();
        } else {
            int[] colors = getCustomColors();
            colorInt = colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF;
        }

        WorldParticle particle = new WorldParticle(
                x, y, z,
                new Color(colorInt),
                (float) (random.nextDouble() * 180),
                (float) (random.nextDouble() * 5 + 5),
                0,
                selectedMode,
                selectedPhysics,
                selectedMode.equals("Glyph") ? ParticleData.getRandomGlyphTexture() :
                selectedMode.equals("Things") ? ParticleData.getRandomGlyphAltTexture() : null,
                0,
                regularScale.getValue(),
                0,
                this
        );

        particles.add(particle);

        if (selectedMode.equals("Network")) {
            if (spatialGrid == null) {
                spatialGrid = new SpatialGrid3D<>(linkDistance.getValue());
            }
            networkParticles.add(particle);
            spatialGrid.insert(particle, x, y, z);
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        MatrixStack stack = event.getStack();

        if (mc.player != null && mc.world != null) {
            long currentTime = System.currentTimeMillis();

            if (mode.isSelected("Firefly") && !fireflyParticles.isEmpty()) {
                for (FireFlyParticle fireflyParticle : fireflyParticles) {
                    if (!fireflyParticle.isVisible()) continue;

                    fireflyParticle.render(stack);
                }
            }

            for (WorldParticle particle : particles) {
                if (!particle.isVisible()) continue;

                particle.render(stack, currentTime);
            }

            for (WorldParticle particle : geometricsParticles) {
                if (!particle.isVisible()) continue;

                particle.render(stack, currentTime);
            }

            if (mode.isSelected("Network") && spatialGrid != null && !networkParticles.isEmpty()) {
                renderNetworkLinks(stack, currentTime);
            }
        }
    }

    private boolean isParticleVisible(WorldParticle particle) {
        float size = particle.getScale() * 0.07f;
        Box particleBox = new Box(
                particle.getX() - size, particle.getY() - size, particle.getZ() - size,
                particle.getX() + size, particle.getY() + size, particle.getZ() + size
        );
        return ProjectionUtil.canSee(particleBox);
    }

    private boolean isFireflyVisible(FireFlyParticle firefly) {
        float size = fireflyScale.getValue() * 0.5f;
        Box particleBox = new Box(
                firefly.getPosX() - size, firefly.getPosY() - size, firefly.getPosZ() - size,
                firefly.getPosX() + size, firefly.getPosY() + size, firefly.getPosZ() + size
        );
        return ProjectionUtil.canSee(particleBox);
    }

    private void renderNetworkLinks(MatrixStack matrices, long currentTime) {
        if (networkParticles.size() < 2 || spatialGrid == null) return;

        float maxLinkDistance = linkDistance.getValue();
        int maxLinks = (int) maxLinksPerParticle.getValue();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        RenderSystem.enableDepthTest();

        int lineCount = 0;

        int estimatedPairs = Math.min(networkParticles.size() * maxLinks / 2, 1000);
        Set<ParticlePair> processedPairs = new HashSet<>(estimatedPairs);

        double cameraX = mc.gameRenderer.getCamera().getPos().x;
        double cameraY = mc.gameRenderer.getCamera().getPos().y;
        double cameraZ = mc.gameRenderer.getCamera().getPos().z;

        for (WorldParticle p1 : networkParticles) {
            if (!p1.isVisible()) continue;

            double posX1 = MathUtil.interpolate(p1.getPx(), p1.getX());
            double posY1 = MathUtil.interpolate(p1.getPy(), p1.getY()) + 0.1;
            double posZ1 = MathUtil.interpolate(p1.getPz(), p1.getZ());

            double camDistSq = (posX1 - cameraX) * (posX1 - cameraX) +
                    (posY1 - cameraY) * (posY1 - cameraY) +
                    (posZ1 - cameraZ) * (posZ1 - cameraZ);

            int effectiveMaxLinks;
            if (camDistSq < 100) {
                effectiveMaxLinks = maxLinks;
            } else if (camDistSq < 400) {
                effectiveMaxLinks = Math.max(1, maxLinks / 2);
            } else {
                effectiveMaxLinks = Math.max(1, maxLinks / 4);
            }

            List<SpatialGrid3D.GridEntry<WorldParticle>> nearbyEntries = spatialGrid.queryRadiusWithPositions(
                    (float) posX1, (float) posY1, (float) posZ1, maxLinkDistance
            );

            if (nearbyEntries.size() > effectiveMaxLinks) {
                nearbyEntries.sort((e1, e2) -> {
                    double dist1Sq = (e1.getX() - posX1) * (e1.getX() - posX1) +
                            (e1.getY() - posY1) * (e1.getY() - posY1) +
                            (e1.getZ() - posZ1) * (e1.getZ() - posZ1);
                    double dist2Sq = (e2.getX() - posX1) * (e2.getX() - posX1) +
                            (e2.getY() - posY1) * (e2.getY() - posY1) +
                            (e2.getZ() - posZ1) * (e2.getZ() - posZ1);
                    return Double.compare(dist1Sq, dist2Sq);
                });
                nearbyEntries = nearbyEntries.subList(0, effectiveMaxLinks);
            }

            int linksDrawn = 0;
            for (SpatialGrid3D.GridEntry<WorldParticle> entry : nearbyEntries) {
                if (linksDrawn >= effectiveMaxLinks) break;

                WorldParticle p2 = entry.getObject();

                if (p1 == p2) continue;

                if (!p2.isVisible()) continue;

                ParticlePair pair = new ParticlePair(p1, p2);
                if (processedPairs.contains(pair)) continue;
                processedPairs.add(pair);

                double posX2 = MathUtil.interpolate(p2.getPx(), p2.getX());
                double posY2 = MathUtil.interpolate(p2.getPy(), p2.getY()) + 0.1;
                double posZ2 = MathUtil.interpolate(p2.getPz(), p2.getZ());

                double dx = posX2 - posX1;
                double dy = posY2 - posY1;
                double dz = posZ2 - posZ1;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

                if (dist < maxLinkDistance && dist > 0.01) {
                    float lineAlpha = (float) (1.0 - (dist / maxLinkDistance));

                    float particleAlpha1 = p1.getAlpha();
                    float particleAlpha2 = p2.getAlpha();

                    float alpha = Math.min(lineAlpha, Math.min(particleAlpha1, particleAlpha2));

                    if (camDistSq > 100) {
                        float distFade = Math.max(0.1f, 1.0f - (float) (camDistSq - 100) / 300);
                        alpha *= distFade;
                    }

                    int color1, color2;
                    if (colorMode.isSelected("Sync")) {
                        int baseColor = ColorUtil.getClientColor();
                        color1 = ColorUtil.multAlpha(baseColor, alpha);
                        color2 = color1;
                    } else {
                        int[] colors = getCustomColors();
                        if (colors != null && colors.length > 0) {
                            if (colorAnimation.isSelected("Vertex")) {
                                int offset1 = System.identityHashCode(p1) % 360;
                                int offset2 = System.identityHashCode(p2) % 360;
                                color1 = ParticleColorUtil.getVertexGradientColor(offset1, colors, alpha);
                                color2 = ParticleColorUtil.getVertexGradientColor(offset2, colors, alpha);
                            } else {
                                color1 = ParticleColorUtil.getWaveColor(colors, alpha, p1.getColorOffset());
                                color2 = ParticleColorUtil.getWaveColor(colors, alpha, p2.getColorOffset());
                            }
                        } else {
                            color1 = ColorUtil.multAlpha(0xFFFFFFFF, alpha);
                            color2 = color1;
                        }
                    }

                    bufferBuilder.vertex(matrix, (float) posX1, (float) posY1, (float) posZ1)
                            .color(((color1 >> 16) & 0xFF) / 255f,
                                    ((color1 >> 8) & 0xFF) / 255f,
                                    (color1 & 0xFF) / 255f,
                                    ((color1 >> 24) & 0xFF) / 255f);

                    bufferBuilder.vertex(matrix, (float) posX2, (float) posY2, (float) posZ2)
                            .color(((color2 >> 16) & 0xFF) / 255f,
                                    ((color2 >> 8) & 0xFF) / 255f,
                                    (color2 & 0xFF) / 255f,
                                    ((color2 >> 24) & 0xFF) / 255f);
                    lineCount++;
                    linksDrawn++;
                }
            }
        }

        if (lineCount > 0) {
            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        }

        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private record ParticlePair(WorldParticle p1, WorldParticle p2) {
        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof ParticlePair(WorldParticle other1, WorldParticle other2))) return false;
            return (p1 == other1 && p2 == other2) || (p1 == other2 && p2 == other1);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(p1) + System.identityHashCode(p2);
        }
    }

    @Override
    public void deactivate() {
        super.deactivate();
        particles.clear();
        networkParticles.clear();
        geometricsParticles.clear();
        fireflyParticles.clear();
        if (spatialGrid != null) {
            spatialGrid = null;
        }
    }
}

package padej.soup.implement.features.modules.particles;

import lombok.Getter;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.IParticleModule;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.particle.ParticleUpdateExecutor;
import padej.soup.base.util.spatial.SpatialGrid3D;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.particles.render.NetworkRenderer;
import padej.soup.implement.features.modules.particles.types.WorldParticle;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

public class TotemParticles extends Module implements IParticleModule {

    public static TotemParticles getInstance() {
        return Instance.get(TotemParticles.class);
    }

    public final SelectSetting colorMode = new SelectSetting("setting.totemparticles.colormode.name", "setting.totemparticles.colormode.desc")
            .value("Sync", "Vanilla", "Custom").selected("Vanilla");
    private final SelectSetting customColorsCount = new SelectSetting("setting.totemparticles.colorcount.name", "setting.totemparticles.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    private final MultiColorSetting customColors = new MultiColorSetting("setting.totemparticles.gradientcolors.name", "setting.totemparticles.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    public final SelectSetting colorAnimation = new SelectSetting("setting.totemparticles.coloranimation.name", "setting.totemparticles.coloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    private final MultiSelectSetting mode = new MultiSelectSetting("setting.totemparticles.mode.name", "setting.totemparticles.mode.desc")
            .value("Stars", "Hearts", "Bloom", "Glyph", "Things", "Blink", "Coron", "Dollar", "Flame", "Geometric", "Snowflake", "Logo", "Virus", "SoupAPI Old", "Sword", "Network", "Cube", "Pyramid")
            .selected("Bloom");
    private final MultiSelectSetting physics = new MultiSelectSetting("setting.totemparticles.physics.name", "setting.totemparticles.physics.desc")
            .value("Fall", "Fly")
            .selected("Fly");

    private final ValueSetting particleCount = new ValueSetting("setting.totemparticles.particlecount.name", "setting.totemparticles.particlecount.desc")
            .setValue(30).range(10, 70);
    private final ValueSetting emitterDuration = new ValueSetting("setting.totemparticles.emitterduration.name", "setting.totemparticles.emitterduration.desc")
            .setValue(30).range(10, 60);
    private final ValueSetting lifeTime = new ValueSetting("setting.totemparticles.lifetime.name", "setting.totemparticles.lifetime.desc")
            .setValue(3).range(1, 10);
    private final ValueSetting speed = new ValueSetting("setting.totemparticles.speed.name", "setting.totemparticles.speed.desc")
            .setValue(0.5f).range(0.1f, 3.0f);
    private final ValueSetting scale = new ValueSetting("setting.totemparticles.scale.name", "setting.totemparticles.scale.desc")
            .setValue(1.5f).range(0.5f, 3f);


    public final ValueSetting linkDistance = new ValueSetting("setting.totemparticles.linkdistance.name", "setting.totemparticles.linkdistance.desc")
            .setValue(1.0f).range(0.5f, 2.0f)
            .visible(() -> mode.getSelected().contains("Network"));

    private final CopyOnWriteArrayList<WorldParticle> particles = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<WorldParticle> networkParticles = new CopyOnWriteArrayList<>();
    private final List<Emitter> emitters = new ArrayList<>();
    @Getter
    private SpatialGrid3D<WorldParticle> spatialGrid = null;

    public TotemParticles() {
        super("module.totemparticles.name", ModuleCategory.PARTICLES);
        GroupSetting colorGroup = new GroupSetting("group.totemparticles.colors.name", "group.totemparticles.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting appearanceGroup = new GroupSetting("group.totemparticles.appearance.name", "group.totemparticles.appearance.desc", false)
                .settings(mode, physics);
        GroupSetting behaviorGroup = new GroupSetting("group.totemparticles.behavior.name", "group.totemparticles.behavior.desc", false)
                .settings(particleCount, emitterDuration, lifeTime, speed, scale);
        setup(colorGroup, appearanceGroup, behaviorGroup, linkDistance);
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

    public void onTotemPop(Entity entity) {
        if (mc.player == null || mc.world == null) return;

        emitters.add(new Emitter(entity, System.currentTimeMillis(), (int) emitterDuration.getValue()));

        for (int i = 0; i < particleCount.getValue(); i++) {
            spawnParticle(entity);
        }
    }

    private void spawnParticle(Entity entity) {
        String selectedMode = getRandomMode();
        String selectedPhysics = selectedMode.equals("Network") ? "Fly" : getRandomPhysics();

        float x = (float) entity.getX();
        float y = (float) (entity.getY() + entity.getHeight() / 2);
        float z = (float) entity.getZ();

        int colorInt = getParticleColor();

        ThreadLocalRandom random = ThreadLocalRandom.current();

        WorldParticle particle = new WorldParticle(
                x, y, z,
                new Color(colorInt),
                (float) (random.nextDouble() * 180),
                (float) (random.nextDouble() * 25 + 5),
                0,
                selectedMode,
                selectedPhysics,
                selectedMode.equals("Glyph") ? ParticleData.getRandomGlyphTexture() :
                selectedMode.equals("Things") ? ParticleData.getRandomGlyphAltTexture() : null,
                lifeTime.getValue(),
                scale.getValue(),
                speed.getValue(),
                this
        ) {
            @Override
            protected void initMotion(float speed) {

                double scale = 0.1 * speed;

                ThreadLocalRandom rng = ThreadLocalRandom.current();
                this.motionX = (float) (rng.nextGaussian() * scale);
                this.motionY = (float) (rng.nextGaussian() * scale);
                this.motionZ = (float) (rng.nextGaussian() * scale);
            }
        };

        particles.add(particle);

        if (selectedMode.equals("Network")) {
            if (spatialGrid == null) {
                spatialGrid = new SpatialGrid3D<>(linkDistance.getValue());
            }
            networkParticles.add(particle);
            spatialGrid.insert(particle, x, y, z);
        }
    }

    private int getParticleColor() {
        if (colorMode.isSelected("Sync")) {
            return ColorUtil.getClientColor();
        } else if (colorMode.isSelected("Vanilla")) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            if (random.nextDouble() < 0.25) {
                float r = (float) random.nextDouble(0.6, 0.8);
                float g = (float) random.nextDouble(0.6, 0.9);
                float b = (float) random.nextDouble(0.0, 0.2);
                int rgb = ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
                return 0xFF000000 | rgb;
            } else {
                float r = (float) random.nextDouble(0.1, 0.3);
                float g = (float) random.nextDouble(0.4, 0.7);
                float b = (float) random.nextDouble(0.0, 0.2);
                int rgb = ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
                return 0xFF000000 | rgb;
            }
        } else {
            int[] colors = getCustomColors();
            return colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF;
        }
    }

    private String getRandomMode() {
        List<String> selected = mode.getSelected();
        if (selected.isEmpty()) return "Stars";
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

        emitters.removeIf(emitter -> {
            if (emitter.tick(currentTime)) {
                return true;
            }
            int perTick = Math.max(1, (int) particleCount.getValue() / (int) emitterDuration.getValue());
            for (int i = 0; i < perTick; i++) {
                spawnParticle(emitter.entity);
            }
            return false;
        });

        List<WorldParticle> toRemove = ParticleUpdateExecutor.updateParticles(particles, currentTime, p -> true);

        for (WorldParticle particle : toRemove) {
            particles.remove(particle);
            if (particle.getParticleMode().equals("Network")) {
                if (spatialGrid != null) {
                    spatialGrid.remove(particle, particle.getX(), particle.getY(), particle.getZ());
                }
                networkParticles.remove(particle);
            }
        }

        if (spatialGrid != null && !networkParticles.isEmpty()) {
            for (WorldParticle particle : networkParticles) {
                spatialGrid.update(particle, particle.getPx(), particle.getPy(), particle.getPz(),
                        particle.getX(), particle.getY(), particle.getZ());
            }
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        MatrixStack stack = event.getStack();

        if (mc.player != null && mc.world != null) {
            long currentTime = System.currentTimeMillis();

            for (WorldParticle particle : particles) {
                particle.render(stack, currentTime);
            }

            if (mode.isSelected("Network") && spatialGrid != null && !networkParticles.isEmpty()) {
                NetworkRenderer.renderNetworkLinks(stack, networkParticles, spatialGrid, currentTime, linkDistance.getValue(), this);
            }
        }
    }

    private record Emitter(Entity entity, long startTime, int duration) {

        public boolean tick(long currentTime) {
            long durationMs = duration * 50L;
                return currentTime - startTime > durationMs;
            }
        }

    @Override
    public void deactivate() {
        super.deactivate();
        particles.clear();
        networkParticles.clear();
        emitters.clear();
        if (spatialGrid != null) {
            spatialGrid = null;
        }
    }
}

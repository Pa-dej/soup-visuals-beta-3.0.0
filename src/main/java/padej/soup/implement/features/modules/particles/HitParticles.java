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
import padej.soup.implement.events.player.EventAttack;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.particles.render.NetworkRenderer;
import padej.soup.implement.features.modules.particles.types.WorldParticle;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

public class HitParticles extends Module implements IParticleModule {

    public static HitParticles getInstance() {
        return Instance.get(HitParticles.class);
    }

    public final SelectSetting colorMode = new SelectSetting("setting.hitparticles.colormode.name", "setting.hitparticles.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    private final SelectSetting customColorsCount = new SelectSetting("setting.hitparticles.colorcount.name", "setting.hitparticles.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    private final MultiColorSetting customColors = new MultiColorSetting("setting.hitparticles.gradientcolors.name", "setting.hitparticles.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    public final SelectSetting colorAnimation = new SelectSetting("setting.hitparticles.coloranimation.name", "setting.hitparticles.coloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    private final MultiSelectSetting mode = new MultiSelectSetting("setting.hitparticles.mode.name", "setting.hitparticles.mode.desc")
            .selected("Stars", "Hearts", "Bloom")
            .value("Stars", "Hearts", "Bloom", "Glyph", "Things", "Blink", "Coron", "Dollar", "Flame", "Geometric", "Snowflake", "Logo", "Virus", "SoupAPI Old", "Sword", "Network", "Cube", "Pyramid");
    private final MultiSelectSetting physics = new MultiSelectSetting("setting.hitparticles.physics.name", "setting.hitparticles.physics.desc")
            .selected("Fly")
            .value("Fall", "Fly");
    private final ValueSetting scale = new ValueSetting("setting.hitparticles.scale.name", "setting.hitparticles.scale.desc").setValue(3f).range(1f, 10f);

    private final ColorSetting healColor = new ColorSetting("setting.hitparticles.healcolor.name", "setting.hitparticles.healcolor.desc").value(0xFF2FD940);
    private final ColorSetting damageColor = new ColorSetting("setting.hitparticles.damagecolor.name", "setting.hitparticles.damagecolor.desc").value(0xFFF12733);

    public final ValueSetting linkDistance = new ValueSetting("setting.hitparticles.linkdistance.name", "setting.hitparticles.linkdistance.desc")
            .setValue(3f).range(1f, 10f)
            .visible(() -> mode.getSelected().contains("Network"));


    private final SelectSetting spawnLocation = new SelectSetting("setting.hitparticles.spawnloc.name", "setting.hitparticles.spawnloc.desc")
            .value("Center", "Hit Loc").selected("Hit Loc");
    private final BooleanSetting showSelf = new BooleanSetting("setting.hitparticles.showself.name", "setting.hitparticles.showself.desc").setValue(true);
    private final BooleanSetting onlyCrits = new BooleanSetting("setting.hitparticles.onlycrits.name", "setting.hitparticles.onlycrits.desc").setValue(false);
    private final ValueSetting amount = new ValueSetting("setting.hitparticles.amount.name", "setting.hitparticles.amount.desc").setValue(2).range(1, 5);
    private final ValueSetting spawnFrequency = new ValueSetting("setting.hitparticles.spawnfrequency.name", "setting.hitparticles.spawnfrequency.desc").setValue(1).range(1, 10);

    private final ValueSetting lifeTime = new ValueSetting("setting.hitparticles.lifetime.name", "setting.hitparticles.lifetime.desc").setValue(2).range(1, 15);
    private final ValueSetting speed = new ValueSetting("setting.hitparticles.speed.name", "setting.hitparticles.speed.desc").setValue(2).range(1, 20);

    private final HashMap<Integer, Float> healthMap = new HashMap<>();
    private boolean wasLastAttackCrit = false;
    private final CopyOnWriteArrayList<WorldParticle> particles = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<WorldParticle> networkParticles = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Emitter> emitters = new CopyOnWriteArrayList<>();
    @Getter
    private SpatialGrid3D<WorldParticle> spatialGrid = null;

    public HitParticles() {
        super("module.hitparticles.name", ModuleCategory.PARTICLES);
        GroupSetting colorGroup = new GroupSetting("group.hitparticles.colors.name", "group.hitparticles.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting textColorGroup = new GroupSetting("group.hitparticles.textcolors.name", "group.hitparticles.textcolors.desc", false)
                .settings(healColor, damageColor)
                .visible(() -> mode.getSelected().contains("Text"));
        GroupSetting appearanceGroup = new GroupSetting("group.hitparticles.appearance.name", "group.hitparticles.appearance.desc", false)
                .settings(mode, physics, scale);
        GroupSetting behaviorGroup = new GroupSetting("group.hitparticles.behavior.name", "group.hitparticles.behavior.desc", false)
                .settings(lifeTime, speed);
        GroupSetting spawnGroup = new GroupSetting("group.hitparticles.spawn.name", "group.hitparticles.spawn.desc", false)
                .settings(spawnLocation, showSelf, onlyCrits, amount, spawnFrequency);
        setup(colorGroup, textColorGroup, appearanceGroup, behaviorGroup, spawnGroup, linkDistance);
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

    @Override
    public int getHealColor() {
        return healColor.getColor();
    }

    @Override
    public int getDamageColor() {
        return damageColor.getColor();
    }

    private String getRandomMode() {
        List<String> selected = mode.getSelected().stream()
                .filter(m -> !m.equals("Text"))
                .toList();
        if (selected.isEmpty()) return "Stars";
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    private String getRandomPhysics() {
        List<String> selected = physics.getSelected();
        if (selected.isEmpty()) return "Fall";
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    private boolean isCrit() {
        PlayerEntity player = mc.player;
        if (player == null) return false;
        boolean bl = player.getAttackCooldownProgress(0.5f) > 0.9f;

        return bl &&
                player.fallDistance > 0.0F &&
                !player.isOnGround() &&
                !player.isClimbing() &&
                !player.isTouchingWater() &&
                !player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS) &&
                !player.hasVehicle() &&
                !player.isSprinting();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        long currentTime = System.currentTimeMillis();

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

        if (mc.player != null) {
            float currentCooldown = mc.player.getAttackCooldownProgress(0.5f);

            if (currentCooldown > 0.9f) {
                wasLastAttackCrit = isCrit();
            }
        }

        if (!emitters.isEmpty()) {
            for (Emitter emitter : emitters) {
                spawnParticlesFromEmitter(emitter);
            }

            emitters.removeIf(emitter -> emitter.tick(currentTime));
        }

        if (mode.isSelected("Text")) {
            for (net.minecraft.entity.Entity entity : mc.world.getEntities()) {
                if (entity == null || mc.player.squaredDistanceTo(entity) > 256f || !entity.isAlive() || !(entity instanceof LivingEntity lent))
                    continue;

                int colorInt;
                if (colorMode.isSelected("Sync")) {
                    colorInt = ColorUtil.getClientColor();
                } else {
                    int[] colors = getCustomColors();
                    colorInt = colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF;
                }

                float health = lent.getHealth() + lent.getAbsorptionAmount();
                float lastHealth = healthMap.getOrDefault(entity.getId(), health);
                healthMap.put(entity.getId(), health);
                if (lastHealth == health)
                    continue;

                ThreadLocalRandom random = ThreadLocalRandom.current();
                particles.add(new WorldParticle(
                        (float) lent.getX(),
                        (float) (lent.getY() + random.nextDouble() * lent.getHeight()),
                        (float) lent.getZ(),
                        new Color(colorInt),
                        (float) (random.nextDouble() * 180),
                        (float) (random.nextDouble() * 25 + 5),
                        health - lastHealth,
                        "Text",
                        getRandomPhysics(),
                        null,
                        lifeTime.getValue(),
                        scale.getValue(),
                        speed.getValue(),
                        this
                ));
            }
        }

    }

    @EventHandler
    public void onAttack(EventAttack event) {
        if (mc.player == null || mc.world == null) return;

        if (event.isPre()) {
            if (mc.player.getAttackCooldownProgress(0.5f) > 0.9f) {
                wasLastAttackCrit = isCrit();
            }
            return;
        }

        if (event.getTarget() == null) return;

        if (!showSelf.isValue() && event.getTarget() == mc.player) return;

        if (onlyCrits.isValue() && !wasLastAttackCrit) return;

        Vec3d point = spawnLocation.isSelected("Hit Loc")
                ? event.getHitPos()
                : getEntityCenter(event.getTarget());

        if (point != null) {
            emitters.add(new Emitter(point, System.currentTimeMillis(), (int) spawnFrequency.getValue()));
        }
    }

    private Vec3d getEntityCenter(Entity target) {
        if (target == null) return null;
        return target.getPos().add(0, target.getHeight() / 2.0, 0);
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

    private void spawnParticlesFromEmitter(Emitter emitter) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < amount.getValue(); i++) {
            String selectedMode = getRandomMode();
            String selectedPhysics = selectedMode.equals("Network") ? "Fly" : getRandomPhysics();

            int colorInt;
            if (colorMode.isSelected("Sync")) {
                colorInt = ColorUtil.getClientColor();
            } else {
                int[] colors = getCustomColors();
                colorInt = colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF;
            }

            float x = (float) emitter.position.x;
            float y = (float) emitter.position.y;
            float z = (float) emitter.position.z;

            WorldParticle particle = new WorldParticle(
                    x, y, z,
                    new Color(colorInt),
                    (float) (random.nextDouble() * 360),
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
                    ThreadLocalRandom rng = ThreadLocalRandom.current();
                    float scale = speed * 0.05f;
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
    }

    private record Emitter(Vec3d position, long startTime, int duration) {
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

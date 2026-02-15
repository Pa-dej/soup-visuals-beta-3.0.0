package padej.soup.implement.features.modules.other;

import lombok.Getter;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.IParticleModule;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.particle.ParticleUpdateExecutor;
import padej.soup.base.util.spatial.SpatialGrid3D;
import padej.soup.implement.events.player.EventAttack;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.particles.ParticleData;
import padej.soup.implement.features.modules.particles.render.NetworkRenderer;
import padej.soup.implement.features.modules.particles.types.WorldParticle;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

public class KillEffect extends Module implements IParticleModule {

    private final Map<Entity, EntityHealthData> trackedEntities = new ConcurrentHashMap<>();

    private final Map<Entity, Long> recentlyAttacked = new ConcurrentHashMap<>();

    private final Map<Entity, Long> recentlyAttackedByFriends = new ConcurrentHashMap<>();

    private static final long ATTACK_TIMEOUT = 5000;

    private final CopyOnWriteArrayList<WorldParticle> particles = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<WorldParticle> networkParticles = new CopyOnWriteArrayList<>();
    @Getter
    private SpatialGrid3D<WorldParticle> spatialGrid = null;

    @Getter
    private final SelectSetting effectType = new SelectSetting("setting.killeffect.effecttype.name", "setting.killeffect.effecttype.desc")
            .value("Particles", "Thunder").selected("Particles");

    @Getter
    private final SelectSetting friendEffectType = new SelectSetting("setting.killeffect.friendeffecttype.name", "setting.killeffect.friendeffecttype.desc")
            .value("Particles", "Thunder").selected("Thunder");

    @Getter
    private final BooleanSetting showForFriends = new BooleanSetting("setting.killeffect.showforfriends.name", "setting.killeffect.showforfriends.desc")
            .setValue(true);

    @Getter
    private final SelectSetting targetType = new SelectSetting("setting.killeffect.targettype.name", "setting.killeffect.targettype.desc")
            .value("Mobs", "Player", "Both").selected("Both");

    private boolean isParticleMode() {
        return effectType.isSelected("Particles") || (showForFriends.isValue() && friendEffectType.isSelected("Particles"));
    }

    public final SelectSetting colorMode = new SelectSetting("setting.killeffect.colormode.name", "setting.killeffect.colormode.desc")
            .value("Sync", "Custom").selected("Sync")
            .visible(this::isParticleMode);

    private final SelectSetting customColorsCount = new SelectSetting("setting.killeffect.colorcount.name", "setting.killeffect.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom") && isParticleMode());

    private final MultiColorSetting customColors = new MultiColorSetting("setting.killeffect.gradientcolors.name", "setting.killeffect.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom") && isParticleMode());

    public final SelectSetting colorAnimation = new SelectSetting("setting.killeffect.coloranimation.name", "setting.killeffect.coloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom") && isParticleMode());

    private final MultiSelectSetting mode = new MultiSelectSetting("setting.killeffect.mode.name", "setting.killeffect.mode.desc")
            .value("Stars", "Hearts", "Bloom", "Glyph", "Things", "Blink", "Coron", "Dollar", "Flame", "Geometric", "Snowflake", "Logo", "Virus", "SoupAPI Old", "Sword", "Network", "Cube", "Pyramid")
            .selected("Stars", "Hearts", "Bloom")
            .visible(this::isParticleMode);

    private final MultiSelectSetting physics = new MultiSelectSetting("setting.killeffect.physics.name", "setting.killeffect.physics.desc")
            .value("Fall", "Fly", "Emerge")
            .selected("Emerge")
            .visible(this::isParticleMode);

    private final ValueSetting scale = new ValueSetting("setting.killeffect.scale.name", "setting.killeffect.scale.desc")
            .setValue(1.5f).range(0.5f, 5f)
            .visible(this::isParticleMode);

    private final ValueSetting lifeTime = new ValueSetting("setting.killeffect.lifetime.name", "setting.killeffect.lifetime.desc")
            .setValue(3).range(1, 10)
            .visible(this::isParticleMode);

    private final ValueSetting speed = new ValueSetting("setting.killeffect.speed.name", "setting.killeffect.speed.desc")
            .setValue(1.0f).range(0.1f, 3.0f)
            .visible(this::isParticleMode);

    private final ValueSetting amount = new ValueSetting("setting.killeffect.amount.name", "setting.killeffect.amount.desc")
            .setValue(30).range(10, 70)
            .visible(this::isParticleMode);

    @Getter
    public final ValueSetting linkDistance = new ValueSetting("setting.killeffect.linkdistance.name", "setting.killeffect.linkdistance.desc")
            .setValue(1.0f).range(0.5f, 2.0f)
            .visible(() -> isParticleMode() && mode.getSelected().contains("Network"));


    @Getter
    private final BooleanSetting enableSound = new BooleanSetting("setting.killeffect.enablesound.name", "setting.killeffect.enablesound.desc")
            .setValue(false);

    @Getter
    private final SelectSetting soundType = new SelectSetting("setting.killeffect.soundtype.name", "setting.killeffect.soundtype.desc")
            .value("Abmiss", "Critow", "Final Blink", "Final Pok", "Neptune", "Rust Headshot", "Whii")
            .selected("Neptune")
            .visible(enableSound::isValue);

    @Getter
    private final ValueSetting soundVolume = new ValueSetting("setting.killeffect.soundvolume.name", "setting.killeffect.soundvolume.desc")
            .setValue(1.0f).range(0.1f, 2.0f)
            .visible(enableSound::isValue);

    @Getter
    private final ValueSetting soundPitch = new ValueSetting("setting.killeffect.soundpitch.name", "setting.killeffect.soundpitch.desc")
            .setValue(1.0f).range(0.5f, 2.0f)
            .visible(enableSound::isValue);

    public static KillEffect getInstance() {
        return Instance.get(KillEffect.class);
    }

    public KillEffect() {
        super("module.killeffect.name", ModuleCategory.OTHER);

        GroupSetting effectGroup = new GroupSetting("group.killeffect.effect.name", "group.killeffect.effect.desc", false)
                .settings(effectType, friendEffectType, showForFriends, targetType);

        GroupSetting colorGroup = new GroupSetting("group.killeffect.colors.name", "group.killeffect.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation)
                .visible(this::isParticleMode);

        GroupSetting appearanceGroup = new GroupSetting("group.killeffect.appearance.name", "group.killeffect.appearance.desc", false)
                .settings(mode, physics, scale)
                .visible(this::isParticleMode);

        GroupSetting behaviorGroup = new GroupSetting("group.killeffect.behavior.name", "group.killeffect.behavior.desc", false)
                .settings(lifeTime, speed, amount)
                .visible(this::isParticleMode);

        GroupSetting soundGroup = new GroupSetting("group.killeffect.sound.name", "group.killeffect.sound.desc", false)
                .settings(enableSound, soundType, soundVolume, soundPitch);

        setup(effectGroup, colorGroup, appearanceGroup, behaviorGroup, linkDistance, soundGroup);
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
        List<String> selected = mode.getSelected();
        if (selected.isEmpty()) return "Stars";
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    private String getRandomPhysics() {
        List<String> selected = physics.getSelected();
        if (selected.isEmpty()) return "Emerge";
        return selected.get(ThreadLocalRandom.current().nextInt(selected.size()));
    }

    @EventHandler
    public void onAttack(EventAttack event) {
        if (mc.player == null || mc.world == null) return;
        if (event.isPre()) return;

        Entity target = event.getTarget();
        if (!(target instanceof LivingEntity)) return;

        recentlyAttacked.put(target, System.currentTimeMillis());
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.player == null || mc.world == null) return;

        long currentTime = System.currentTimeMillis();

        List<WorldParticle> toRemove = ParticleUpdateExecutor.updateParticles(particles, currentTime, p -> true);

        toRemove.forEach(particle -> {
            particles.remove(particle);
            if (particle.getParticleMode().equals("Network")) {
                if (spatialGrid != null) {
                    spatialGrid.remove(particle, particle.getX(), particle.getY(), particle.getZ());
                }
                networkParticles.remove(particle);
            }
        });

        if (spatialGrid != null && !networkParticles.isEmpty()) {
            for (WorldParticle particle : networkParticles) {
                spatialGrid.update(particle, particle.getPx(), particle.getPy(), particle.getPz(),
                        particle.getX(), particle.getY(), particle.getZ());
            }
        }

        recentlyAttacked.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > ATTACK_TIMEOUT
        );
        recentlyAttackedByFriends.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > ATTACK_TIMEOUT
        );

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity livingEntity)) continue;
            if (entity == mc.player) continue;

            float currentHealth = livingEntity.getHealth();

            EntityHealthData data = trackedEntities.computeIfAbsent(entity, k ->
                new EntityHealthData(currentHealth, livingEntity.getMaxHealth())
            );

            if (currentHealth < data.previousHealth) {
                Entity attacker = livingEntity.getAttacker();
                if (attacker instanceof PlayerEntity && FriendUtils.isFriend(attacker)) {
                    recentlyAttackedByFriends.put(entity, currentTime);
                }
            }

            if (data.wasAlive && !livingEntity.isAlive()) {
                if (recentlyAttacked.containsKey(entity)) {
                    onEntityKilled(entity, livingEntity, false);
                } else if (recentlyAttackedByFriends.containsKey(entity)) {
                    onEntityKilled(entity, livingEntity, true);
                }
            } else if (data.previousHealth > 0 && currentHealth <= 0) {
                if (recentlyAttacked.containsKey(entity)) {
                    onEntityKilled(entity, livingEntity, false);
                } else if (recentlyAttackedByFriends.containsKey(entity)) {
                    onEntityKilled(entity, livingEntity, true);
                }
            } else if (data.previousHealth > 2.0f && currentHealth <= 2.0f) {
                if (recentlyAttacked.containsKey(entity)) {
                    data.markedForKill = true;
                    data.killedByFriend = false;
                    data.killMarkTime = currentTime;
                } else if (recentlyAttackedByFriends.containsKey(entity)) {
                    data.markedForKill = true;
                    data.killedByFriend = true;
                    data.killMarkTime = currentTime;
                }
            }

            data.previousHealth = currentHealth;
            data.wasAlive = livingEntity.isAlive();
        }

        trackedEntities.entrySet().removeIf(entry -> {
            Entity ent = entry.getKey();
            EntityHealthData data = entry.getValue();

            if (data.markedForKill && ent.isRemoved()) {
                if (recentlyAttacked.containsKey(ent)) {
                    onEntityKilled(ent, (LivingEntity) ent, false);
                } else if (recentlyAttackedByFriends.containsKey(ent)) {
                    onEntityKilled(ent, (LivingEntity) ent, true);
                }
                return true;
            }

            if (ent.isRemoved() || !ent.isAlive()) {
                if (recentlyAttacked.containsKey(ent) && data.previousHealth <= 2.0f) {
                    onEntityKilled(ent, (LivingEntity) ent, false);
                } else if (recentlyAttackedByFriends.containsKey(ent) && data.previousHealth <= 2.0f) {
                    onEntityKilled(ent, (LivingEntity) ent, true);
                }
                return true;
            }

            if (data.markedForKill && currentTime - data.killMarkTime > 1000) {
                data.markedForKill = false;
            }

            return false;
        });
    }

    private void onEntityKilled(Entity entity, LivingEntity livingEntity, boolean killedByFriend) {
        recentlyAttacked.remove(entity);
        recentlyAttackedByFriends.remove(entity);
        trackedEntities.remove(entity);

        boolean isPlayer = entity instanceof PlayerEntity;
        String targetTypeSelected = targetType.getSelected();

        if (targetTypeSelected.equals("Player") && !isPlayer) {
            return;
        } else if (targetTypeSelected.equals("Mobs") && isPlayer) {
            return;
        }

        if (killedByFriend && !showForFriends.isValue()) {
            return;
        }

        String selectedEffectType = killedByFriend ? friendEffectType.getSelected() : effectType.getSelected();

        Vec3d position = entity.getPos().add(0, livingEntity.getHeight() / 2.0, 0);

        if (selectedEffectType.equals("Particles")) {
            spawnParticlesEffect(position);
        } else if (selectedEffectType.equals("Thunder")) {
            spawnThunderEffect(position);
        }

        if (enableSound.isValue()) {
            playKillSound();
        }
    }

    private void playKillSound() {
        SoundEvent sound = switch (soundType.getSelected()) {
            case "Abmiss" -> SoundManager.KILL_ABMISS;
            case "Critow" -> SoundManager.KILL_CRITOW;
            case "Final Blink" -> SoundManager.KILL_FINAL_BLINK;
            case "Final Pok" -> SoundManager.KILL_FINAL_POK;
            case "Neptune" -> SoundManager.KILL_NEPTUNE;
            case "Rust Headshot" -> SoundManager.KILL_RUST_HEADSHOT;
            case "Whii" -> SoundManager.KILL_WHII;
            default -> SoundManager.KILL_NEPTUNE;
        };

        SoundManager.playSound(sound, soundVolume.getValue(), soundPitch.getValue());
    }

    private void spawnParticlesEffect(Vec3d position) {
        int colorInt;
        if (colorMode.isSelected("Sync")) {
            colorInt = ColorUtil.getClientColor();
        } else {
            int[] colors = getCustomColors();
            colorInt = colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF;
        }

        for (int i = 0; i < amount.getValue(); i++) {
            String selectedMode = getRandomMode();
            String selectedPhysics = selectedMode.equals("Network") ? "Fly" : getRandomPhysics();

            float x = (float) position.x;
            float y = (float) position.y;
            float z = (float) position.z;

            ThreadLocalRandom random = ThreadLocalRandom.current();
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

    private void spawnThunderEffect(Vec3d position) {
        if (mc.world == null) return;

        LightningEntity lightning = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
        lightning.refreshPositionAfterTeleport(position);
        lightning.setCosmetic(true);

        mc.world.addEntity(lightning);
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        MatrixStack stack = event.getStack();

        if (mc.player != null && mc.world != null) {
            long currentTime = System.currentTimeMillis();

            for (WorldParticle particle : particles) {
                particle.render(stack, currentTime);
            }

            if (mode.getSelected().contains("Network") && spatialGrid != null && !networkParticles.isEmpty()) {
                NetworkRenderer.renderNetworkLinks(stack, networkParticles, spatialGrid, currentTime, linkDistance.getValue(), this);
            }
        }
    }

    @Override
    public void deactivate() {
        super.deactivate();
        particles.clear();
        networkParticles.clear();
        trackedEntities.clear();
        recentlyAttacked.clear();
        recentlyAttackedByFriends.clear();
        if (spatialGrid != null) {
            spatialGrid = null;
        }
    }

    private static class EntityHealthData {
        float previousHealth;
        float maxHealth;
        boolean wasAlive;
        boolean markedForKill;
        boolean killedByFriend;
        long killMarkTime;

        EntityHealthData(float currentHealth, float maxHealth) {
            this.previousHealth = currentHealth;
            this.maxHealth = maxHealth;
            this.wasAlive = true;
            this.markedForKill = false;
            this.killedByFriend = false;
            this.killMarkTime = 0;
        }
    }
}

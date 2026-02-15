package padej.soup.implement.features.modules.particles;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.animation.Interpolations;
import padej.soup.base.util.animation.ThreeStageAnimation;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.other.StopWatch;
import padej.soup.base.util.render.HitBubblesRenderer;
import padej.soup.implement.events.player.EventAttack;
import padej.soup.implement.events.render.WorldRenderEvent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class HitBubbles extends Module {

    final List<Bubble> bubbles = new ArrayList<>();
    boolean wasLastAttackCrit = false;

    public static HitBubbles getInstance() {
        return Instance.get(HitBubbles.class);
    }

    public final SelectSetting colorMode = new SelectSetting("setting.hitbubbles.colormode.name", "setting.hitbubbles.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    public final SelectSetting customColorsCount = new SelectSetting("setting.hitbubbles.colorcount.name", "setting.hitbubbles.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    public final MultiColorSetting customColors = new MultiColorSetting("setting.hitbubbles.gradientcolors.name", "setting.hitbubbles.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    public final SelectSetting colorAnimation = new SelectSetting("setting.hitbubbles.coloranimation.name", "setting.hitbubbles.coloranimation.desc")
            .value("Wave", "Vertexes").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    final SelectSetting bubbleTexture = new SelectSetting("setting.hitbubbles.bubblestyle.name", "setting.hitbubbles.bubblestyle.desc")
            .value("Default", "Bold", "Portal", "Soup").selected("Portal");
    public final SelectSetting animationType = new SelectSetting("setting.hitbubbles.animationtype.name", "setting.hitbubbles.animationtype.desc")
            .value("Fade", "Scale", "Both").selected("Both");

    public final ValueSetting appearDuration = new ValueSetting("setting.hitbubbles.appearduration.name", "setting.hitbubbles.appearduration.desc")
            .setValue(0.3f).range(0.1f, 3.0f);
    public final ValueSetting existDuration = new ValueSetting("setting.hitbubbles.existduration.name", "setting.hitbubbles.existduration.desc")
            .setValue(0.5f).range(0.1f, 3.0f);
    public final ValueSetting disappearDuration = new ValueSetting("setting.hitbubbles.disappearduration.name", "setting.hitbubbles.disappearduration.desc")
            .setValue(0.5f).range(0.1f, 3.0f);

    public final SelectSetting appearInterpolation = new SelectSetting("setting.hitbubbles.appearinterpolation.name", "setting.hitbubbles.appearinterpolation.desc")
            .value(Interpolations.getAllNames()).selected("Bounce");
    public final SelectSetting disappearInterpolation = new SelectSetting("setting.hitbubbles.disappearinterpolation.name", "setting.hitbubbles.disappearinterpolation.desc")
            .value(Interpolations.getAllNames()).selected("Smooth");
    public final ValueSetting rotateSpeed = new ValueSetting("setting.hitbubbles.rotatespeed.name", "setting.hitbubbles.rotatespeed.desc")
            .setValue(2.0f).range(0.5f, 5.0f);
    public final ValueSetting scale = new ValueSetting("setting.hitbubbles.scale.name", "setting.hitbubbles.scale.desc")
            .setValue(0.75f).range(0.5f, 2.0f);

    public final BooleanSetting onlyCrits = new BooleanSetting("setting.hitbubbles.onlycrits.name", "setting.hitbubbles.onlycrits.desc")
            .setValue(false);

    public HitBubbles() {
        super("module.hitbubbles.name", ModuleCategory.PARTICLES);
        GroupSetting colorGroup = new GroupSetting("group.hitbubbles.colors.name", "group.hitbubbles.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting durationGroup = new GroupSetting("group.hitbubbles.duration.name", "group.hitbubbles.duration.desc", false)
                .settings(appearDuration, existDuration, disappearDuration);
        GroupSetting animationGroup = new GroupSetting("group.hitbubbles.animation.name", "group.hitbubbles.animation.desc", false)
                .settings(appearInterpolation, disappearInterpolation, rotateSpeed, scale);
        setup(colorGroup, bubbleTexture, animationType, durationGroup, animationGroup, onlyCrits);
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
    public void onAttack(EventAttack event) {
        if (mc.player == null || mc.world == null) return;

        if (event.isPre()) {
            if (mc.player.getAttackCooldownProgress(0.5f) > 0.9f) {
                wasLastAttackCrit = isCrit();
            }
            return;
        }

        if (event.getTarget() == null) return;

        if (onlyCrits.isValue() && !wasLastAttackCrit) return;

        Vec3d point = event.getHitPos();
        if (point != null) {
            Vec3d fromPos = mc.player.getEyePos();
            Vec3d direction = point.subtract(fromPos).normalize();

            float yaw = (float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.asin(direction.y));

            bubbles.add(new Bubble(point, -yaw, pitch, new StopWatch(), mc.player));
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (mc.world == null || mc.player == null) return;

        bubbles.removeIf(bubble -> {
            double elapsedSeconds = bubble.timer.elapsedTime() / 1000.0;
            double totalDuration = getTotalAnimationDuration();
            return elapsedSeconds > totalDuration;
        });

        if (bubbles.isEmpty()) return;

        for (Bubble bubble : bubbles) {
            bubble.updateRotation(this);
            bubble.updateAnimation(this);
            HitBubblesRenderer.renderBubble(bubble.pos, bubble.yaw, bubble.pitch, bubble.timer, bubble.rotationAngle, this, bubble.animation);
        }
    }

    @Override
    public void deactivate() {
        bubbles.clear();
    }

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

    public double getTotalAnimationDuration() {
        return appearDuration.getValue() + existDuration.getValue() + disappearDuration.getValue();
    }

    public ThreeStageAnimation createAnimation() {
        return new ThreeStageAnimation(
            appearDuration.getValue(),
            existDuration.getValue(),
            disappearDuration.getValue(),
            Interpolations.getByName(appearInterpolation.getSelected()),
            Interpolations.getByName(disappearInterpolation.getSelected())
        );
    }

    public Identifier getBubbleTexture() {
        return switch (this.bubbleTexture.getSelected()) {
            case "Default" -> Identifier.of("textures/circles/circle.png");
            case "Bold" -> Identifier.of("textures/circles/circle_bold.png");
            case "Portal" -> Identifier.of("textures/circles/portal.png");
            case "Soup" -> Identifier.of("textures/circles/soup.png");
            default -> null;
        };
    }

    private static class Bubble {
        final Vec3d pos;
        final float yaw;
        final float pitch;
        final StopWatch timer;
        final PlayerEntity player;
        float rotationAngle;
        final float angularVelocity;
        long lastUpdateTime;
        ThreeStageAnimation animation;

        Bubble(Vec3d pos, float yaw, float pitch, StopWatch timer, PlayerEntity player) {
            this.pos = pos;
            this.yaw = yaw;
            this.pitch = pitch;
            this.timer = timer;
            this.player = player;
            this.rotationAngle = 0;
            this.angularVelocity = (float) (ThreadLocalRandom.current().nextDouble(1, 3));
            this.lastUpdateTime = System.currentTimeMillis();
        }

        void updateAnimation(HitBubbles module) {
            if (animation == null) {
                animation = module.createAnimation();
            }
        }

        void updateRotation(HitBubbles module) {
            long currentTime = System.currentTimeMillis();
            float deltaTime = (currentTime - lastUpdateTime) / 1000f;
            lastUpdateTime = currentTime;

            deltaTime = Math.min(deltaTime, 0.1f);

            double elapsedSeconds = timer.elapsedTime() / 1000.0;
            if (animation != null) {
                ThreeStageAnimation.AnimationStage stage = animation.getStage(elapsedSeconds);

                float frameTime = 1.0f / 60.0f;
                float normalizedDelta = deltaTime / frameTime;

                switch (stage) {
                    case APPEAR:
                        rotationAngle -= angularVelocity * normalizedDelta * module.rotateSpeed.getValue();
                        break;
                    case EXIST:
                        rotationAngle -= angularVelocity * normalizedDelta * module.rotateSpeed.getValue();
                        break;
                    case DISAPPEAR:
                        double disappearProgress = (elapsedSeconds - animation.getAppearDuration() - animation.getExistDuration()) / animation.getDisappearDuration();
                        float fadeFactor = (float) (1.0 - disappearProgress);
                        rotationAngle -= angularVelocity * normalizedDelta * fadeFactor * module.rotateSpeed.getValue();
                        break;
                    case FINISHED:
                        break;
                }
            }
        }
    }
}

package padej.soup.implement.features.modules.visuals;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.other.StopWatch;
import padej.soup.base.util.render.JumpCircleRenderer;
import padej.soup.base.util.animation.ThreeStageAnimation;
import padej.soup.base.util.animation.Interpolations;
import padej.soup.implement.events.player.JumpEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JumpCircles extends Module {

    List<Circle> circles = new ArrayList<>();

    public static JumpCircles getInstance() {
        return Instance.get(JumpCircles.class);
    }

    public final SelectSetting colorMode = new SelectSetting("setting.jumpcircles.colormode.name", "setting.jumpcircles.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    public final SelectSetting customColorsCount = new SelectSetting("setting.jumpcircles.colorcount.name", "setting.jumpcircles.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    public final MultiColorSetting customColors = new MultiColorSetting("setting.jumpcircles.gradientcolors.name", "setting.jumpcircles.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    public final SelectSetting colorAnimation = new SelectSetting("setting.jumpcircles.coloranimation.name", "setting.jumpcircles.coloranimation.desc")
            .value("Wave", "Vertexes").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    SelectSetting circleTexture = new SelectSetting("setting.jumpcircles.circlestyle.name", "setting.jumpcircles.circlestyle.desc")
            .value("Default", "Bold", "Portal", "Soup").selected("Default");
    public final SelectSetting animationType = new SelectSetting("setting.jumpcircles.animationtype.name", "setting.jumpcircles.animationtype.desc")
            .value("Fade", "Scale", "Both").selected("Both");

    public final ValueSetting appearDuration = new ValueSetting("setting.jumpcircles.appearduration.name", "setting.jumpcircles.appearduration.desc")
            .setValue(1.0f).range(0.1f, 3.0f);
    public final ValueSetting existDuration = new ValueSetting("setting.jumpcircles.existduration.name", "setting.jumpcircles.existduration.desc")
            .setValue(1.5f).range(0.1f, 3.0f);
    public final ValueSetting disappearDuration = new ValueSetting("setting.jumpcircles.disappearduration.name", "setting.jumpcircles.disappearduration.desc")
            .setValue(1.0f).range(0.1f, 3.0f);

    public final SelectSetting appearInterpolation = new SelectSetting("setting.jumpcircles.appearinterpolation.name", "setting.jumpcircles.appearinterpolation.desc")
            .value(Interpolations.getAllNames()).selected("Bounce");
    public final SelectSetting disappearInterpolation = new SelectSetting("setting.jumpcircles.disappearinterpolation.name", "setting.jumpcircles.disappearinterpolation.desc")
            .value(Interpolations.getAllNames()).selected("Smooth");
    public final ValueSetting rotateSpeed = new ValueSetting("setting.jumpcircles.rotatespeed.name", "setting.jumpcircles.rotatespeed.desc")
            .setValue(2.0f).range(0.5f, 5.0f);
    public final ValueSetting circleScale = new ValueSetting("setting.jumpcircles.circlescale.name", "setting.jumpcircles.circlescale.desc")
            .setValue(1.0f).range(0.5f, 3.0f);

    public JumpCircles() {
        super("module.jumpcircles.name", ModuleCategory.VISUALS);
        GroupSetting colorGroup = new GroupSetting("group.jumpcircles.colors.name", "group.jumpcircles.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting appearanceGroup = new GroupSetting("group.jumpcircles.appearance.name", "group.jumpcircles.appearance.desc", false)
                .settings(circleTexture, animationType);
        GroupSetting durationGroup = new GroupSetting("group.jumpcircles.duration.name", "group.jumpcircles.duration.desc", false)
                .settings(appearDuration, existDuration, disappearDuration);
        GroupSetting animationGroup = new GroupSetting("group.jumpcircles.animation.name", "group.jumpcircles.animation.desc", false)
                .settings(appearInterpolation, disappearInterpolation, rotateSpeed, circleScale);
        setup(colorGroup, appearanceGroup, durationGroup, animationGroup);
    }

    @Override
    public void deactivate() {
        circles.clear();
    }

    @EventHandler
    public void onJump(JumpEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player == null) return;

        Vec3d pos = new Vec3d(player.getX(), player.getY(), player.getZ());
        circles.add(new Circle(pos, new StopWatch(), player));
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (mc.world == null || mc.player == null) return;

        circles.removeIf(circle -> {
            double elapsedSeconds = circle.timer.elapsedTime() / 1000.0;
            double totalDuration = getTotalAnimationDuration();
            return elapsedSeconds > totalDuration;
        });

        if (circles.isEmpty()) return;

        for (Circle circle : circles) {
            circle.updateRotation(this);
            circle.updateAnimation(this);
            JumpCircleRenderer.renderCircle(circle.pos, circle.timer, circle.rotationAngle, this, circle.animation);
        }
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

    public Identifier getCircleTexture() {
        return switch (this.circleTexture.getSelected()) {
            case "Default" -> Identifier.of("textures/circles/circle.png");
            case "Bold" -> Identifier.of("textures/circles/circle_bold.png");
            case "Portal" -> Identifier.of("textures/circles/portal.png");
            case "Soup" -> Identifier.of("textures/circles/soup.png");
            default -> null;
        };
    }

    private static class Circle {
        final Vec3d pos;
        final StopWatch timer;
        final PlayerEntity player;
        float rotationAngle;
        final float angularVelocity;
        long lastUpdateTime;
        ThreeStageAnimation animation;

        Circle(Vec3d pos, StopWatch timer, PlayerEntity player) {
            this.pos = pos;
            this.timer = timer;
            this.player = player;
            this.rotationAngle = 0;
            this.angularVelocity = (float) (Math.random() * 2 + 1);
            this.lastUpdateTime = System.currentTimeMillis();
        }

        void updateAnimation(JumpCircles module) {
            if (animation == null) {
                animation = module.createAnimation();
            }
        }

        void updateRotation(JumpCircles module) {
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

package padej.soup.implement.features.modules.other;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.render.EndCrystalRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EndCrystal extends Module {

    public static EndCrystal getInstance() {
        return Instance.get(EndCrystal.class);
    }

    public static class PhantomCrystal {
        public final Vec3d pos;
        public final DecelerateAnimation animation;
        public final float outerGlassYaw;
        public final float outerGlassPivotY;

        public PhantomCrystal(Vec3d pos, float outerGlassYaw, float outerGlassPivotY, int duration) {
            this.pos = pos;
            this.animation = new DecelerateAnimation();
            this.animation.setMs(duration);
            this.animation.setValue(1.0);
            this.animation.setDirection(Direction.FORWARDS);
            this.outerGlassYaw = outerGlassYaw;
            this.outerGlassPivotY = outerGlassPivotY;
        }

        public boolean isFinished() {
            return animation.isDone();
        }
    }

    public record CrystalModelState(float outerGlassYaw, float outerGlassPivotY) {
    }

    @Getter
    private final List<PhantomCrystal> phantomCrystals = new ArrayList<>();
    private final Map<Vec3d, CrystalModelState> activeCrystals = new HashMap<>();
    @Getter
    @Setter
    private net.minecraft.client.render.entity.model.EndCrystalEntityModel crystalModel;

    private final SelectSetting colorMode = new SelectSetting("setting.endcrystal.colormode.name", "setting.endcrystal.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    private final SelectSetting customColorsCount = new SelectSetting("setting.endcrystal.colorcount.name", "setting.endcrystal.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    private final MultiColorSetting customColors = new MultiColorSetting("setting.endcrystal.gradientcolors.name", "setting.endcrystal.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    private final SelectSetting colorAnimation = new SelectSetting("setting.endcrystal.coloranimation.name", "setting.endcrystal.coloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    private final MultiSelectSetting modelParts = new MultiSelectSetting("setting.endcrystal.modelparts.name", "setting.endcrystal.modelparts.desc")
            .value("Outer Glass", "Inner Glass", "Cube")
            .selected("Outer Glass", "Inner Glass", "Cube");
    private final ValueSetting yOffset = new ValueSetting("setting.endcrystal.yoffset.name", "setting.endcrystal.yoffset.desc")
            .setValue(0.0f).range(-2.0f, 2.0f);
    private final ValueSetting size = new ValueSetting("setting.endcrystal.size.name", "setting.endcrystal.size.desc")
            .setValue(2.0f).range(0.5f, 3.0f);

    private final ValueSetting animationSpeed = new ValueSetting("setting.endcrystal.animationspeed.name", "setting.endcrystal.animationspeed.desc")
            .setValue(1.0f).range(0.1f, 3.0f);

    private final ValueSetting breakDuration = new ValueSetting("setting.endcrystal.breakduration.name", "setting.endcrystal.breakduration.desc")
            .setValue(1.0f).range(0.1f, 3.0f);
    private final ValueSetting breakScaleMultiplier = new ValueSetting("setting.endcrystal.breakscalemultiplier.name", "setting.endcrystal.breakscalemultiplier.desc")
            .setValue(0.5f).range(0.0f, 2.0f);

    public EndCrystal() {
        super("module.endcrystal.name", ModuleCategory.OTHER);
        GroupSetting colorGroup = new GroupSetting("group.endcrystal.colors.name", "group.endcrystal.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting modelGroup = new GroupSetting("group.endcrystal.model.name", "group.endcrystal.model.desc", false)
                .settings(modelParts, yOffset, size);
        GroupSetting animationGroup = new GroupSetting("group.endcrystal.animations.name", "group.endcrystal.animations.desc", false)
                .settings(animationSpeed, breakDuration, breakScaleMultiplier);
        setup(colorGroup, modelGroup, animationGroup);
    }

    public void drawCrystals(WorldRenderContext context) {
        EndCrystalRenderer.drawCrystals(context, this);
    }

    public void renderCrystal(net.minecraft.client.render.entity.state.EndCrystalEntityRenderState state,
                              MatrixStack matrixStack,
                              int light,
                              net.minecraft.client.render.entity.model.EndCrystalEntityModel model,
                              VertexConsumerProvider vertexConsumerProvider) {
        EndCrystalRenderer.renderCrystal(state, matrixStack, light, model, vertexConsumerProvider, this);
    }

    public float getSize() {
        return size.getValue();
    }

    public float getYOffset() {
        return yOffset.getValue();
    }

    public boolean isVertexMode() {
        return colorAnimation.isSelected("Vertex") && colorMode.isSelected("Custom");
    }

    public boolean isWaveMode() {
        return colorAnimation.isSelected("Wave");
    }

    public boolean isSyncMode() {
        return colorMode.isSelected("Sync");
    }

    public boolean isOuterGlassVisible() {
        return modelParts.isSelected("Outer Glass");
    }

    public boolean isInnerGlassVisible() {
        return modelParts.isSelected("Inner Glass");
    }

    public boolean isCubeVisible() {
        return modelParts.isSelected("Cube");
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

    public void trackCrystal(Vec3d pos, float outerGlassYaw, float outerGlassPivotY) {
        activeCrystals.put(pos, new CrystalModelState(outerGlassYaw, outerGlassPivotY));
    }

    public void clearTracking() {
        activeCrystals.clear();
    }

    public void checkRemovedCrystal(Vec3d crystalPos) {
        Vec3d closestPos = null;
        CrystalModelState closestState = null;
        double minDistance = 0.1;

        for (Map.Entry<Vec3d, CrystalModelState> entry : activeCrystals.entrySet()) {
            double dist = entry.getKey().distanceTo(crystalPos);
            if (dist < minDistance) {
                closestPos = entry.getKey();
                closestState = entry.getValue();
                minDistance = dist;
            }
        }

        if (closestPos != null && closestState != null) {
            addPhantomCrystal(closestPos, closestState);

            activeCrystals.remove(closestPos);
        }
    }

    private void addPhantomCrystal(Vec3d pos, CrystalModelState state) {
        int durationMs = (int) (600 / breakDuration.getValue());
        phantomCrystals.add(new PhantomCrystal(pos, state.outerGlassYaw, state.outerGlassPivotY, durationMs));
    }

    public float getBreakScaleMultiplier() {
        return breakScaleMultiplier.getValue();
    }

    public float getAnimationSpeed() {
        return animationSpeed.getValue();
    }
}

package padej.soup.implement.features.modules.hud;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.render.CrosshairRenderer;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CrossHair extends Module {
    public static CrossHair getInstance() {
        return Instance.get(CrossHair.class);
    }

    public float prevYaw, prevPitch;

    public float xAnim, yAnim;

    final SelectSetting styleSetting = new SelectSetting("setting.crosshair.style.name", "setting.crosshair.style.desc").value("Cross", "Blob", "Ring").selected("Cross");
    final SelectSetting animationTypeSetting = new SelectSetting("setting.crosshair.animationtype.name", "setting.crosshair.animationtype.desc")
            .value("Ease Out", "Spring", "Decelerate", "Fast", "Smooth", "Balanced", "Elastic", "Bounce")
            .selected("Ease Out")
            .visible(() -> styleSetting.isSelected("Blob"));

    final ValueSetting size1Setting = new ValueSetting("setting.crosshair.width.name", "setting.crosshair.width.desc")
            .setValue(4)
            .range(2, 10)
            .visible(() -> styleSetting.isSelected("Cross"));
    final ValueSetting size2Setting = new ValueSetting("setting.crosshair.height.name", "setting.crosshair.height.desc")
            .setValue(1)
            .range(1, 4)
            .visible(() -> styleSetting.isSelected("Cross"));
    final ValueSetting blobSizeSetting = new ValueSetting("setting.crosshair.blobsize.name", "setting.crosshair.blobsize.desc")
            .setValue(6)
            .range(4, 16)
            .visible(() -> styleSetting.isSelected("Blob"));
    final ValueSetting blobThicknessSetting = new ValueSetting("setting.crosshair.blobthickness.name", "setting.crosshair.blobthickness.desc")
            .setValue(2)
            .range(1, 5)
            .visible(() -> styleSetting.isSelected("Blob"));

    final ValueSetting attackSizeMultiplierSetting = new ValueSetting("setting.crosshair.attacksizemultiplier.name", "setting.crosshair.attacksizemultiplier.desc")
            .setValue(0.9f)
            .range(0f, 2f)
            .visible(() -> styleSetting.isSelected("Blob"));
    final ValueSetting entityWidthMultiplierSetting = new ValueSetting("setting.crosshair.entitywidthmultiplier.name", "setting.crosshair.entitywidthmultiplier.desc")
            .setValue(0.7f)
            .range(0f, 2f)
            .visible(() -> styleSetting.isSelected("Blob"));
    final ValueSetting entityHeightMultiplierSetting = new ValueSetting("setting.crosshair.entityheightmultiplier.name", "setting.crosshair.entityheightmultiplier.desc")
            .setValue(0.2f)
            .range(0f, 1f)
            .visible(() -> styleSetting.isSelected("Blob"));
    final ValueSetting hitStretchMultiplierSetting = new ValueSetting("setting.crosshair.hitstretchmultiplier.name", "setting.crosshair.hitstretchmultiplier.desc")
            .setValue(3f)
            .range(0f, 5f)
            .visible(() -> styleSetting.isSelected("Blob"));

    final BooleanSetting enableFillSetting = new BooleanSetting("setting.crosshair.enablefill.name", "setting.crosshair.enablefill.desc")
            .setValue(true)
            .visible(() -> styleSetting.isSelected("Blob"));
    final ValueSetting fillMaxAlphaSetting = new ValueSetting("setting.crosshair.fillmaxalpha.name", "setting.crosshair.fillmaxalpha.desc")
            .setValue(0.5f)
            .range(0f, 1f)
            .visible(() -> styleSetting.isSelected("Blob") && enableFillSetting.isValue());

    final ValueSetting outlineThicknessSetting = new ValueSetting("setting.crosshair.outlinethickness.name", "setting.crosshair.outlinethickness.desc")
            .setValue(3.5f)
            .range(0f, 10f)
            .visible(() -> styleSetting.isSelected("Blob"));

    final ValueSetting colorAnimationSpeedSetting = new ValueSetting("setting.crosshair.coloranimationspeed.name", "setting.crosshair.coloranimationspeed.desc")
            .setValue(2f)
            .range(1f, 10f)
            .visible(() -> styleSetting.isSelected("Blob"));
    final ValueSetting hitAnimationSpeedSetting = new ValueSetting("setting.crosshair.hitanimationspeed.name", "setting.crosshair.hitanimationspeed.desc")
            .setValue(5f)
            .range(1f, 10f)
            .visible(() -> styleSetting.isSelected("Blob"));

    final ValueSetting ringSizeSetting = new ValueSetting("setting.crosshair.ringsize.name", "setting.crosshair.ringsize.desc")
            .setValue(18)
            .range(15, 30)
            .visible(() -> styleSetting.isSelected("Ring"));
    final ValueSetting ringThicknessSetting = new ValueSetting("setting.crosshair.ringthickness.name", "setting.crosshair.ringthickness.desc")
            .setValue(0.3f)
            .range(0.1f, 0.5f)
            .visible(() -> styleSetting.isSelected("Ring"));
    final ValueSetting ringRoundnessSetting = new ValueSetting("setting.crosshair.ringroundness.name", "setting.crosshair.ringroundness.desc")
            .setValue(0.15f)
            .range(0f, 0.3f)
            .visible(() -> styleSetting.isSelected("Ring"));

    final ValueSetting attackSetting = new ValueSetting("setting.crosshair.attackindent.name", "setting.crosshair.attackindent.desc")
            .setValue(10)
            .range(0, 20);
    final ValueSetting indentSetting = new ValueSetting("setting.crosshair.indent.name", "setting.crosshair.indent.desc")
            .setValue(0)
            .range(0, 5);

    final BooleanSetting dynamicSetting = new BooleanSetting("setting.crosshair.dynamic.name", "setting.crosshair.dynamic.desc")
            .setValue(false);
    final BooleanSetting dynamicInvertSetting = new BooleanSetting("setting.crosshair.dynamicinvert.name", "setting.crosshair.dynamicinvert.desc")
            .setValue(true).visible(dynamicSetting::isValue);
    final ValueSetting dynamicRangeSetting = new ValueSetting("setting.crosshair.dynamicrange.name", "setting.crosshair.dynamicrange.desc")
            .setValue(15)
            .range(5, 30)
            .visible(dynamicSetting::isValue);
    final ValueSetting dynamicSpeedSetting = new ValueSetting("setting.crosshair.dynamicspeed.name", "setting.crosshair.dynamicspeed.desc")
            .setValue(3f)
            .range(1f, 10f)
            .visible(dynamicSetting::isValue);
    final ValueSetting dynamicBackSpeedSetting = new ValueSetting("setting.crosshair.dynamicbackspeed.name", "setting.crosshair.dynamicbackspeed.desc")
            .setValue(5f)
            .range(1f, 10f)
            .visible(dynamicSetting::isValue);

    final BooleanSetting invertColorSetting = new BooleanSetting("setting.crosshair.invertcolor.name", "setting.crosshair.invertcolor.desc")
            .setValue(false).visible(() -> styleSetting.getSelected().equals("Cross"));
    final SelectSetting colorMode = new SelectSetting("setting.crosshair.colormode.name", "setting.crosshair.colormode.desc")
            .value("Sync", "Custom").selected("Sync")
            .visible(() -> !(invertColorSetting.isValue() && styleSetting.getSelected().equals("Cross")));
    final SelectSetting customColorsCount = new SelectSetting("setting.crosshair.colorcount.name", "setting.crosshair.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom") && !(invertColorSetting.isValue() && styleSetting.getSelected().equals("Cross")));
    final MultiColorSetting customColors = new MultiColorSetting("setting.crosshair.gradientcolors.name", "setting.crosshair.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom") && !(invertColorSetting.isValue() && styleSetting.getSelected().equals("Cross")));
    final SelectSetting colorAnimation = new SelectSetting("setting.crosshair.coloranimation.name", "setting.crosshair.coloranimation.desc")
            .value("Wave", "Static").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom") && !(invertColorSetting.isValue() && styleSetting.getSelected().equals("Cross")));
    final ColorSetting targetColorSetting = new ColorSetting("setting.crosshair.targetcolor.name", "setting.crosshair.targetcolor.desc").setColor(ColorUtil.RED).visible(() -> !(invertColorSetting.isValue() && styleSetting.getSelected().equals("Cross")));

    public CrossHair() {
        super("module.crosshair.name", ModuleCategory.HUD);
        GroupSetting appearanceGroup = new GroupSetting("group.crosshair.appearance.name", "group.crosshair.appearance.desc", false)
                .settings(styleSetting, animationTypeSetting);
        GroupSetting crossSizeGroup = new GroupSetting("group.crosshair.crosssize.name", "group.crosshair.crosssize.desc", false)
                .settings(size1Setting, size2Setting)
                .visible(() -> styleSetting.isSelected("Cross"));
        GroupSetting blobSizeGroup = new GroupSetting("group.crosshair.blobsize.name", "group.crosshair.blobsize.desc", false)
                .settings(blobSizeSetting, blobThicknessSetting, outlineThicknessSetting)
                .visible(() -> styleSetting.isSelected("Blob"));
        GroupSetting ringSizeGroup = new GroupSetting("group.crosshair.ringsize.name", "group.crosshair.ringsize.desc", false)
                .settings(ringSizeSetting, ringThicknessSetting, ringRoundnessSetting)
                .visible(() -> styleSetting.isSelected("Ring"));
        GroupSetting positionGroup = new GroupSetting("group.crosshair.position.name", "group.crosshair.position.desc", false)
                .settings(attackSetting, indentSetting)
                .visible(() -> styleSetting.isSelected("Cross"));
        GroupSetting dynamicGroup = new GroupSetting("group.crosshair.dynamic.name", "group.crosshair.dynamic.desc", false)
                .settings(dynamicSetting, dynamicInvertSetting, dynamicRangeSetting, dynamicSpeedSetting, dynamicBackSpeedSetting);
        GroupSetting basicColorsGroup = new GroupSetting("group.crosshair.basiccolors.name", "group.crosshair.basiccolors.desc", false)
                .settings(invertColorSetting, colorMode, targetColorSetting);
        GroupSetting customColorsGroup = new GroupSetting("group.crosshair.customcolors.name", "group.crosshair.customcolors.desc", false)
                .settings(customColorsCount, customColors, colorAnimation)
                .visible(() -> colorMode.isSelected("Custom") && !(invertColorSetting.isValue() && styleSetting.getSelected().equals("Cross")));
        GroupSetting blobMultipliersGroup = new GroupSetting("group.crosshair.blobmultipliers.name", "group.crosshair.blobmultipliers.desc", false)
                .settings(attackSizeMultiplierSetting, entityWidthMultiplierSetting, entityHeightMultiplierSetting, hitStretchMultiplierSetting)
                .visible(() -> styleSetting.isSelected("Blob"));
        GroupSetting blobSpeedsGroup = new GroupSetting("group.crosshair.blobspeeds.name", "group.crosshair.blobspeeds.desc", false)
                .settings(colorAnimationSpeedSetting, hitAnimationSpeedSetting)
                .visible(() -> styleSetting.isSelected("Blob"));
        GroupSetting fillGroup = new GroupSetting("group.crosshair.fill.name", "group.crosshair.fill.desc", false)
                .settings(enableFillSetting, fillMaxAlphaSetting)
                .visible(() -> styleSetting.isSelected("Blob"));
        setup(appearanceGroup, crossSizeGroup, blobSizeGroup, ringSizeGroup, positionGroup, dynamicGroup, basicColorsGroup, customColorsGroup, blobMultipliersGroup, blobSpeedsGroup, fillGroup);
    }

    public void onRenderCrossHair() {
        CrosshairRenderer.render(this);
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
}

package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

public class ItemOverlay extends Module {

    public static ItemOverlay getInstance() {
        return Instance.get(ItemOverlay.class);
    }

    @Getter
    private final BooleanSetting enableItemScale = new BooleanSetting("setting.itemoverlay.enableitemscale.name", "setting.itemoverlay.enableitemscale.desc")
            .setValue(false);

    @Getter
    private final ValueSetting itemScale = new ValueSetting("setting.itemoverlay.itemscale.name", "setting.itemoverlay.itemscale.desc")
            .setValue(1.0f)
            .range(0.5f, 2.0f)
            .visible(enableItemScale::isValue);

    @Getter
    private final BooleanSetting customDurabilityBar = new BooleanSetting("setting.itemoverlay.customdurabilitybar.name", "setting.itemoverlay.customdurabilitybar.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting durabilityBarShadow = new BooleanSetting("setting.itemoverlay.durabilitybarshadow.name", "setting.itemoverlay.durabilitybarshadow.desc")
            .setValue(true)
            .visible(customDurabilityBar::isValue);

    @Getter
    private final SelectSetting barColorMode = new SelectSetting("setting.itemoverlay.barcolormode.name", "setting.itemoverlay.barcolormode.desc")
            .value("Sync", "Custom")
            .selected("Sync")
            .visible(customDurabilityBar::isValue);

    @Getter
    private final SelectSetting customBarColorsCount = new SelectSetting("setting.itemoverlay.barcolorcount.name", "setting.itemoverlay.barcolorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet")
            .selected("Solo")
            .visible(() -> customDurabilityBar.isValue() && barColorMode.isSelected("Custom"));

    private final MultiColorSetting customBarColors = new MultiColorSetting("setting.itemoverlay.bargradientcolors.name", "setting.itemoverlay.bargradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> customDurabilityBar.isValue() && barColorMode.isSelected("Custom"));

    @Getter
    private final SelectSetting barColorAnimation = new SelectSetting("setting.itemoverlay.barcoloranimation.name", "setting.itemoverlay.barcoloranimation.desc")
            .value("Wave", "Static")
            .selected("Wave")
            .visible(() -> customDurabilityBar.isValue() && barColorMode.isSelected("Custom"));

    @Getter
    private final BooleanSetting customStackCount = new BooleanSetting("setting.itemoverlay.customstackcount.name", "setting.itemoverlay.customstackcount.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting useCustomFont = new BooleanSetting("setting.itemoverlay.usecustomfont.name", "setting.itemoverlay.usecustomfont.desc")
            .setValue(true)
            .visible(customStackCount::isValue);

    @Getter
    private final BooleanSetting addPrefix = new BooleanSetting("setting.itemoverlay.addprefix.name", "setting.itemoverlay.addprefix.desc")
            .setValue(true)
            .visible(customStackCount::isValue);

    @Getter
    private final BooleanSetting enableCustomColor = new BooleanSetting("setting.itemoverlay.enablecustomcolor.name", "setting.itemoverlay.enablecustomcolor.desc")
            .setValue(false)
            .visible(customStackCount::isValue);

    @Getter
    private final ColorSetting stackCountColor = new ColorSetting("setting.itemoverlay.stackcountcolor.name", "setting.itemoverlay.stackcountcolor.desc")
            .value(0xFFFFFFFF)
            .visible(() -> customStackCount.isValue() && enableCustomColor.isValue());

    @Getter
    private final BooleanSetting customCooldown = new BooleanSetting("setting.itemoverlay.customcooldown.name", "setting.itemoverlay.customcooldown.desc")
            .setValue(true);

    @Getter
    private final SelectSetting cooldownStyle = new SelectSetting("setting.itemoverlay.cooldownstyle.name", "setting.itemoverlay.cooldownstyle.desc")
            .value("Bar", "Ring")
            .selected("Bar")
            .visible(customCooldown::isValue);

    @Getter
    private final BooleanSetting showCooldownNumber = new BooleanSetting("setting.itemoverlay.showcooldownnumber.name", "setting.itemoverlay.showcooldownnumber.desc")
            .setValue(false)
            .visible(customCooldown::isValue);

    @Getter
    private final SelectSetting cooldownColorMode = new SelectSetting("setting.itemoverlay.cooldowncolormode.name", "setting.itemoverlay.cooldowncolormode.desc")
            .value("Sync", "Custom")
            .selected("Sync")
            .visible(customCooldown::isValue);

    @Getter
    private final ColorSetting cooldownColor = new ColorSetting("setting.itemoverlay.cooldowncolor.name", "setting.itemoverlay.cooldowncolor.desc")
            .value(0xFFFFFFFF)
            .visible(() -> customCooldown.isValue() && cooldownColorMode.isSelected("Custom"));

    @Getter
    private final ValueSetting cooldownAlpha = new ValueSetting("setting.itemoverlay.cooldownalpha.name", "setting.itemoverlay.cooldownalpha.desc")
            .setValue(0.5f)
            .range(0.0f, 1.0f)
            .visible(customCooldown::isValue);

    public ItemOverlay() {
        super("module.itemoverlay.name", ModuleCategory.HUD);

        GroupSetting generalGroup = new GroupSetting("group.itemoverlay.general.name", "group.itemoverlay.general.desc", false)
                .settings(enableItemScale, itemScale);

        GroupSetting durabilityGroup = new GroupSetting("group.itemoverlay.durability.name", "group.itemoverlay.durability.desc", false)
                .settings(customDurabilityBar, durabilityBarShadow);

        GroupSetting durabilityColorGroup = new GroupSetting("group.itemoverlay.durabilitycolor.name", "group.itemoverlay.durabilitycolor.desc", false)
                .settings(barColorMode, customBarColorsCount, customBarColors, barColorAnimation)
                .visible(customDurabilityBar::isValue);

        GroupSetting stackCountGroup = new GroupSetting("group.itemoverlay.stackcount.name", "group.itemoverlay.stackcount.desc", false)
                .settings(customStackCount, useCustomFont, addPrefix, enableCustomColor, stackCountColor);

        GroupSetting cooldownGroup = new GroupSetting("group.itemoverlay.cooldown.name", "group.itemoverlay.cooldown.desc", false)
                .settings(customCooldown, cooldownStyle, showCooldownNumber);

        GroupSetting cooldownColorGroup = new GroupSetting("group.itemoverlay.cooldowncolor.name", "group.itemoverlay.cooldowncolor.desc", false)
                .settings(cooldownColorMode, cooldownColor, cooldownAlpha)
                .visible(customCooldown::isValue);

        setup(generalGroup, durabilityGroup, durabilityColorGroup, stackCountGroup, cooldownGroup, cooldownColorGroup);
    }

    public int[] getCustomBarColors() {
        if (!barColorMode.isSelected("Custom")) {
            return null;
        }

        return switch (customBarColorsCount.getSelected()) {
            case "Solo" -> new int[]{customBarColors.getColor1().getColor()};
            case "Duo" -> new int[]{customBarColors.getColor1().getColor(), customBarColors.getColor2().getColor()};
            case "Triple" -> new int[]{customBarColors.getColor1().getColor(), customBarColors.getColor2().getColor(), customBarColors.getColor3().getColor()};
            case "Quartet" -> customBarColors.getColorValues();
            default -> null;
        };
    }
}

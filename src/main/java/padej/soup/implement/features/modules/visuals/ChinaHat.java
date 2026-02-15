package padej.soup.implement.features.modules.visuals;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Getter
public class ChinaHat extends Module {

    public static ChinaHat getInstance() {
        return Instance.get(ChinaHat.class);
    }

    SelectSetting colorMode = new SelectSetting("setting.chinahat.colormode.name", "setting.chinahat.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    SelectSetting customColorsCount = new SelectSetting("setting.chinahat.colorcount.name", "setting.chinahat.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Quartet")
            .visible(() -> colorMode.isSelected("Custom"));
    MultiColorSetting customColors = new MultiColorSetting("setting.chinahat.gradientcolors.name", "setting.chinahat.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));

    ValueSetting centerAlpha = new ValueSetting("setting.chinahat.centeralpha.name", "setting.chinahat.centeralpha.desc")
            .setValue(1.0f).range(0.0f, 1.0f);
    ValueSetting edgeAlpha = new ValueSetting("setting.chinahat.edgealpha.name", "setting.chinahat.edgealpha.desc")
            .setValue(0.4f).range(0.0f, 1.0f);

    BooleanSetting renderOnFriends = new BooleanSetting("setting.chinahat.renderonfriends.name", "setting.chinahat.renderonfriends.desc")
            .setValue(true);
    ValueSetting rotationSpeed = new ValueSetting("setting.chinahat.rotationspeed.name", "setting.chinahat.rotationspeed.desc")
            .setValue(-0.2f).range(-3.0f, 3.0f);

    public ChinaHat() {
        super("module.chinahat.name", ModuleCategory.VISUALS);
        GroupSetting colorGroup = new GroupSetting("group.chinahat.colors.name", "group.chinahat.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors);
        GroupSetting alphaGroup = new GroupSetting("group.chinahat.alpha.name", "group.chinahat.alpha.desc", false)
                .settings(centerAlpha, edgeAlpha);
        setup(colorGroup, alphaGroup, renderOnFriends, rotationSpeed);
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

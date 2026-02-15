package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiSelectSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

public class PlayerInfo extends Module {

    public static PlayerInfo getInstance() {
        return Instance.get(PlayerInfo.class);
    }

    @Getter
    public final SelectSetting position = new SelectSetting("setting.playerinfo.position.name", "setting.playerinfo.position.desc")
            .value("Horizontal", "Vertical").selected("Horizontal");

    @Getter
    public final SelectSetting style = new SelectSetting("setting.playerinfo.style.name", "setting.playerinfo.style.desc")
            .value("Mono", "Split").selected("Split");

    @Getter
    public final BooleanSetting showBackground = new BooleanSetting("setting.playerinfo.showbackground.name", "setting.playerinfo.showbackground.desc")
            .setValue(true);

    @Getter
    public final BooleanSetting coloredSeparators = new BooleanSetting("setting.playerinfo.coloredseparators.name", "setting.playerinfo.coloredseparators.desc")
            .setValue(false).visible(() -> position.isSelected("Horizontal") && style.isSelected("Mono"));

    @Getter
    public final BooleanSetting separatorGradient = new BooleanSetting("setting.playerinfo.separatorgradient.name", "setting.playerinfo.separatorgradient.desc")
            .setValue(false).visible(() -> coloredSeparators.isValue() && position.isSelected("Horizontal") && style.isSelected("Mono"));

    @Getter
    public final MultiSelectSetting playerInfoComponents = new MultiSelectSetting("setting.playerinfo.components.name", "setting.playerinfo.components.desc")
            .value("BPS", "TPS", "XYZ")
            .selected("BPS", "TPS", "XYZ");

    public PlayerInfo() {
        super("module.playerinfo.name", ModuleCategory.HUD);

        GroupSetting appearanceGroup = new GroupSetting("group.playerinfo.appearance.name", "group.playerinfo.appearance.desc", false)
                .settings(position, style, showBackground);
        GroupSetting colorsGroup = new GroupSetting("group.playerinfo.colors.name", "group.playerinfo.colors.desc", false)
                .settings(coloredSeparators, separatorGradient);

        setup(appearanceGroup, colorsGroup, playerInfoComponents);
    }

}

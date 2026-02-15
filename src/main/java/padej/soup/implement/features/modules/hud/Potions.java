package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.base.util.other.Instance;

public class Potions extends Module {

    public static Potions getInstance() {
        return Instance.get(Potions.class);
    }

    @Getter
    private final BooleanSetting showHeader = new BooleanSetting("setting.potions.showheader.name", "setting.potions.showheader.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting darkenHeader = new BooleanSetting("setting.potions.darkenheader.name", "setting.potions.darkenheader.desc")
            .setValue(true).visible(showHeader::isValue);

    @Getter
    private final BooleanSetting romanNumerals = new BooleanSetting("setting.potions.romannumerals.name", "setting.potions.romannumerals.desc")
            .setValue(false);

    @Getter
    private final BooleanSetting coloredEffects = new BooleanSetting("setting.potions.coloredeffects.name", "setting.potions.coloredeffects.desc")
            .setValue(true);

    public Potions() {
        super("module.potions.name", ModuleCategory.HUD);
        GroupSetting headerGroup = new GroupSetting("group.potions.header.name", "group.potions.header.desc", false)
                .settings(showHeader, darkenHeader);
        setup(headerGroup, romanNumerals, coloredEffects);
    }

}

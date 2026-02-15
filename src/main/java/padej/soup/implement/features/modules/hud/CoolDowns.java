package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.base.util.other.Instance;

public class CoolDowns extends Module {

    public static CoolDowns getInstance() {
        return Instance.get(CoolDowns.class);
    }

    @Getter
    private final BooleanSetting showHeader = new BooleanSetting("setting.cooldowns.showheader.name", "setting.cooldowns.showheader.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting darkenHeader = new BooleanSetting("setting.cooldowns.darkenheader.name", "setting.cooldowns.darkenheader.desc")
            .setValue(true).visible(showHeader::isValue);

    public CoolDowns() {
        super("module.cooldowns.name", ModuleCategory.HUD);
        GroupSetting headerGroup = new GroupSetting("group.cooldowns.header.name", "group.cooldowns.header.desc", false)
                .settings(showHeader, darkenHeader);
        setup(headerGroup);
    }

}

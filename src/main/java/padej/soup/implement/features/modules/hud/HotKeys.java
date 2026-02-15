package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

public class HotKeys extends Module {

    public static HotKeys getInstance() {
        return Instance.get(HotKeys.class);
    }

    public final SelectSetting mode = new SelectSetting("setting.hotkeys.mode.name", "setting.hotkeys.mode.desc")
            .value("Active", "All").selected("All");

    @Getter
    private final BooleanSetting showHeader = new BooleanSetting("setting.hotkeys.showheader.name", "setting.hotkeys.showheader.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting darkenHeader = new BooleanSetting("setting.hotkeys.darkenheader.name", "setting.hotkeys.darkenheader.desc")
            .setValue(true).visible(showHeader::isValue);

    public HotKeys() {
        super("module.hotkeys.name", ModuleCategory.HUD);
        GroupSetting headerGroup = new GroupSetting("group.hotkeys.header.name", "group.hotkeys.header.desc", false)
                .settings(showHeader, darkenHeader);
        setup(mode, headerGroup);
    }

}

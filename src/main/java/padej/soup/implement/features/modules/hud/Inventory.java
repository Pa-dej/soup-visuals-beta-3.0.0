package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.base.util.other.Instance;

public class Inventory extends Module {

    public static Inventory getInstance() {
        return Instance.get(Inventory.class);
    }

    @Getter
    private final BooleanSetting showHeader = new BooleanSetting("setting.inventory.showheader.name", "setting.inventory.showheader.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting darkenHeader = new BooleanSetting("setting.inventory.darkenheader.name", "setting.inventory.darkenheader.desc")
            .setValue(true).visible(showHeader::isValue);

    public Inventory() {
        super("module.inventory.name", ModuleCategory.HUD);
        GroupSetting headerGroup = new GroupSetting("group.inventory.header.name", "group.inventory.header.desc", false)
                .settings(showHeader, darkenHeader);
        setup(headerGroup);
    }

}

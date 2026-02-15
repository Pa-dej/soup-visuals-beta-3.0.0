package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

public class ModulesList extends Module {

    public static ModulesList getInstance() {
        return Instance.get(ModulesList.class);
    }

    @Getter
    public final SelectSetting sortMode = new SelectSetting("setting.moduleslist.sortmode.name", "setting.moduleslist.sortmode.desc")
            .value("Length", "Settings Count").selected("Length");

    @Getter
    public final BooleanSetting showBackground = new BooleanSetting("setting.moduleslist.showbackground.name", "setting.moduleslist.showbackground.desc")
            .setValue(true);

    @Getter
    public final BooleanSetting lowercase = new BooleanSetting("setting.moduleslist.lowercase.name", "setting.moduleslist.lowercase.desc")
            .setValue(false);

    @Getter
    public final BooleanSetting gradientText = new BooleanSetting("setting.moduleslist.gradienttext.name", "setting.moduleslist.gradienttext.desc")
            .setValue(true);

    @Getter
    public final BooleanSetting sideLine = new BooleanSetting("setting.moduleslist.sideline.name", "setting.moduleslist.sideline.desc")
            .setValue(true);

    @Getter
    public final BooleanSetting gradientSideLine = new BooleanSetting("setting.moduleslist.gradientsideline.name", "setting.moduleslist.gradientsideline.desc")
            .setValue(true).visible(sideLine::isValue);

    public ModulesList() {
        super("module.moduleslist.name", ModuleCategory.HUD);

        GroupSetting appearanceGroup = new GroupSetting("group.moduleslist.appearance.name", "group.moduleslist.appearance.desc", false)
                .settings(showBackground, lowercase);
        GroupSetting colorsGroup = new GroupSetting("group.moduleslist.colors.name", "group.moduleslist.colors.desc", false)
                .settings(gradientText, sideLine, gradientSideLine);

        setup(sortMode, appearanceGroup, colorsGroup);
    }
}

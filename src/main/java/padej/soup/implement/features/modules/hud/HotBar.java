package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class HotBar extends Module {

    public static HotBar getInstance() {
        return Instance.get(HotBar.class);
    }

    SelectSetting statusBarsMode = new SelectSetting("setting.hotbar.statusbarsmode.name", "setting.hotbar.statusbarsmode.desc")
            .value("Default", "Bars")
            .selected("Default");

    BooleanSetting showBinds = new BooleanSetting("setting.hotbar.showbinds.name", "setting.hotbar.showbinds.desc")
            .setValue(false);

    BooleanSetting barsGlow = new BooleanSetting("setting.hotbar.barsglow.name", "setting.hotbar.barsglow.desc")
            .setValue(true)
            .visible(() -> statusBarsMode.isSelected("Bars"));

    BooleanSetting barsText = new BooleanSetting("setting.hotbar.barstext.name", "setting.hotbar.barstext.desc")
            .setValue(true)
            .visible(() -> statusBarsMode.isSelected("Bars"));

    BooleanSetting experienceBar = new BooleanSetting("setting.hotbar.experiencebar.name", "setting.hotbar.experiencebar.desc")
            .setValue(false)
            .visible(() -> statusBarsMode.isSelected("Bars"));

    public HotBar() {
        super("module.hotbar.name", ModuleCategory.HUD);
        setup(statusBarsMode, showBinds, barsGlow, barsText, experienceBar);
    }

}

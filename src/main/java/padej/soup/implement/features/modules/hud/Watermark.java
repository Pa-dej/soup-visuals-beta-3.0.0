package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiSelectSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

public class Watermark extends Module {

    public static Watermark getInstance() {
        return Instance.get(Watermark.class);
    }

    @Getter
    public final SelectSetting style = new SelectSetting("setting.watermark.style.name", "setting.watermark.style.desc")
            .value("Mono", "Split").selected("Mono");

    @Getter
    public final BooleanSetting showBackground = new BooleanSetting("setting.watermark.showbackground.name", "setting.watermark.showbackground.desc")
            .setValue(true);

    @Getter
    public final BooleanSetting coloredSeparators = new BooleanSetting("setting.watermark.coloredseparators.name", "setting.watermark.coloredseparators.desc")
            .setValue(false).visible(() -> style.isSelected("Mono"));

    @Getter
    public final BooleanSetting separatorGradient = new BooleanSetting("setting.watermark.separatorgradient.name", "setting.watermark.separatorgradient.desc")
            .setValue(false).visible(coloredSeparators::isValue);

    private final MultiSelectSetting clientInfo = new MultiSelectSetting("setting.watermark.clientinfo.name", "setting.watermark.clientinfo.desc")
            .value("Icon", "Client Name", "Role", "User")
            .selected();

    private final MultiSelectSetting systemInfo = new MultiSelectSetting("setting.watermark.systeminfo.name", "setting.watermark.systeminfo.desc")
            .value("FPS", "Server IP", "Ping", "Memory", "CPU")
            .selected("FPS");

    @Getter
    public final MultiSelectSetting watermarkComponents = new CombinedMultiSelectSetting();

    public Watermark() {
        super("module.watermark.name", ModuleCategory.HUD);

        GroupSetting appearanceGroup = new GroupSetting("group.watermark.appearance.name", "group.watermark.appearance.desc", false)
                .settings(style, showBackground);
        GroupSetting colorsGroup = new GroupSetting("group.watermark.colors.name", "group.watermark.colors.desc", false)
                .settings(coloredSeparators, separatorGradient).visible(() -> style.isSelected("Mono"));

        setup(appearanceGroup, colorsGroup, clientInfo, systemInfo);
    }

    private class CombinedMultiSelectSetting extends MultiSelectSetting {
        public CombinedMultiSelectSetting() {
            super("", "");
        }

        @Override
        public java.util.List<String> getSelected() {
            java.util.List<String> combined = new java.util.ArrayList<>();
            combined.addAll(clientInfo.getSelected());
            combined.addAll(systemInfo.getSelected());
            return combined;
        }

        @Override
        public boolean isSelected(String value) {
            return clientInfo.isSelected(value) || systemInfo.isSelected(value);
        }
    }
}

package padej.soup.implement.features.modules.other;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Getter
public class AspectRatio extends Module {

    public static AspectRatio getInstance() {
        return Instance.get(AspectRatio.class);
    }

    BooleanSetting usePreset = new BooleanSetting("setting.aspectratio.usepreset.name", "setting.aspectratio.usepreset.desc")
            .setValue(false);

    SelectSetting preset = new SelectSetting("setting.aspectratio.preset.name", "setting.aspectratio.preset.desc")
            .value("16:9", "5:4", "4:3", "21:9").selected("16:9")
            .visible(usePreset::isValue);

    ValueSetting factor = new ValueSetting("setting.aspectratio.factor.name", "setting.aspectratio.factor.desc")
            .setValue(1.0f).range(0.5f, 1.5f)
            .visible(() -> !usePreset.isValue());

    public AspectRatio() {
        super("module.aspectratio.name", ModuleCategory.OTHER);
        GroupSetting mainGroup = new GroupSetting("group.aspectratio.main.name", "group.aspectratio.main.desc", false)
                .settings(usePreset, preset, factor);
        setup(mainGroup);
    }

    public float getRatio() {
        if (usePreset.isValue()) {
            return switch (preset.getSelected()) {
                case "16:9" -> 16f / 9f;
                case "5:4" -> 5f / 4f;
                case "4:3" -> 4f / 3f;
                case "21:9" -> 21f / 9f;
                default -> 16f / 9f;
            };
        } else {
            return factor.getValue();
        }
    }
}

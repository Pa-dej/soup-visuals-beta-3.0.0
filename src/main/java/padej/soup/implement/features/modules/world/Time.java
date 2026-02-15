package padej.soup.implement.features.modules.world;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Time extends Module {
    public static Time getInstance() {
        return Instance.get(Time.class);
    }

    ValueSetting timeSetting = new ValueSetting("setting.worldtweaks.time.name", "setting.worldtweaks.time.desc")
            .setValue(12).range(0, 24);

    public Time() {
        super("module.time.name", ModuleCategory.WORLD);
        setup(timeSetting);
    }
}

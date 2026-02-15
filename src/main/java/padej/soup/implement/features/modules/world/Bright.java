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
public class Bright extends Module {
    public static Bright getInstance() {
        return Instance.get(Bright.class);
    }

    ValueSetting brightSetting = new ValueSetting("setting.worldtweaks.bright.name", "setting.worldtweaks.bright.desc")
            .setValue(1.0F).range(0.0F, 1.0F);

    public Bright() {
        super("module.bright.name", ModuleCategory.WORLD);
        setup(brightSetting);
    }
}

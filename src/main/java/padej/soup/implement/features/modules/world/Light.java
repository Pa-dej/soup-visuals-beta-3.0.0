package padej.soup.implement.features.modules.world;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Light extends Module {
    public static Light getInstance() {
        return Instance.get(Light.class);
    }

    final BooleanSetting useCustomLightColor = new BooleanSetting("setting.worldtweaks.customlightcolor.name", "setting.worldtweaks.customlightcolor.desc")
            .setValue(false);
    final ColorSetting lightColor = new ColorSetting("setting.worldtweaks.lightcolor.name", "setting.worldtweaks.lightcolor.desc")
            .setColor(0xFF_d97757).visible(useCustomLightColor::isValue);

    public Light() {
        super("module.light.name", ModuleCategory.WORLD);
        GroupSetting lightGroup = new GroupSetting("group.worldtweaks.light.name", "group.worldtweaks.light.desc", false)
                .settings(useCustomLightColor, lightColor);
        setup(lightGroup);
    }
}

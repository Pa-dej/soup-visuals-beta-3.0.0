package padej.soup.implement.features.modules.world;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.render.FogEvent;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Fog extends Module {
    public static Fog getInstance() {
        return Instance.get(Fog.class);
    }

    final ValueSetting distanceSetting = new ValueSetting("setting.worldtweaks.fogdistance.name", "setting.worldtweaks.fogdistance.desc")
            .setValue(100).range(20, 200);
    final BooleanSetting useCustomFogColor = new BooleanSetting("setting.worldtweaks.customfogcolor.name", "setting.worldtweaks.customfogcolor.desc")
            .setValue(false);
    final ColorSetting fogColor = new ColorSetting("setting.worldtweaks.fogcolor.name", "setting.worldtweaks.fogcolor.desc")
            .setColor(0xFF_d97757).visible(useCustomFogColor::isValue);

    public Fog() {
        super("module.fog.name", ModuleCategory.WORLD);
        GroupSetting fogGroup = new GroupSetting("group.worldtweaks.fog.name", "group.worldtweaks.fog.desc", false)
                .settings(distanceSetting, useCustomFogColor, fogColor);
        setup(fogGroup);
    }

    @EventHandler
    public void onFog(FogEvent e) {
        e.setDistance(distanceSetting.getValue());
        e.setColor(useCustomFogColor.isValue() ? fogColor.getColor() : ColorUtil.getClientColor());
        e.cancel();
    }
}

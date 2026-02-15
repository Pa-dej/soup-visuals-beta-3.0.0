package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NoFire extends Module {

    public static NoFire getInstance() {
        return Instance.get(NoFire.class);
    }

    public BooleanSetting hideFire = new BooleanSetting("setting.nofire.hidefire.name", "setting.nofire.hidefire.desc")
            .setValue(false);

    public ValueSetting yOffset = new ValueSetting("setting.nofire.yoffset.name", "setting.nofire.yoffset.desc")
            .setValue(-0.2f).range(-0.5f, 0.0f).visible(() -> !hideFire.isValue());

    public ValueSetting fireAlpha = new ValueSetting("setting.nofire.firealpha.name", "setting.nofire.firealpha.desc")
            .setValue(0.5f).range(0.0f, 1.0f).visible(() -> !hideFire.isValue());

    public NoFire() {
        super("module.nofire.name", ModuleCategory.HUD);
        setup(hideFire, yOffset, fireAlpha);
    }
}


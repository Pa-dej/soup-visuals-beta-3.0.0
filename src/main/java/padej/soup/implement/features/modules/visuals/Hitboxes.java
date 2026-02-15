package padej.soup.implement.features.modules.visuals;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Hitboxes extends Module {

    public static Hitboxes getInstance() {
        return Instance.get(Hitboxes.class);
    }

    SelectSetting renderMode = new SelectSetting("setting.hitboxes.rendermode.name", "setting.hitboxes.rendermode.desc")
            .value("Fill", "Outline", "Both").selected("Both");

    BooleanSetting eyesLine = new BooleanSetting("setting.hitboxes.eyesline.name", "setting.hitboxes.eyesline.desc")
            .setValue(false);

    SelectSetting colorMode = new SelectSetting("setting.hitboxes.colormode.name", "setting.hitboxes.colormode.desc")
            .value("Sync", "Custom").selected("Sync");

    ColorSetting hitboxColor = new ColorSetting("setting.hitboxes.color.name", "setting.hitboxes.color.desc")
            .setColor(-1)
            .visible(() -> colorMode.isSelected("Custom"));

    ColorSetting friendHitboxColor = new ColorSetting("setting.hitboxes.friendcolor.name", "setting.hitboxes.friendcolor.desc")
            .setColor(-16711936)
            .visible(() -> colorMode.isSelected("Custom"));

    public Hitboxes() {
        super("module.hitboxes.name", ModuleCategory.VISUALS);
        GroupSetting renderGroup = new GroupSetting("group.hitboxes.render.name", "group.hitboxes.render.desc", false)
                .settings(renderMode, eyesLine);
        GroupSetting colorGroup = new GroupSetting("group.hitboxes.colors.name", "group.hitboxes.colors.desc", false)
                .settings(colorMode, hitboxColor, friendHitboxColor);
        setup(renderGroup, colorGroup);
    }
}

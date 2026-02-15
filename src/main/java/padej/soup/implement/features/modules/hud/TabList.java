package padej.soup.implement.features.modules.hud;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TabList extends Module {

    public static TabList getInstance() {
        return Instance.get(TabList.class);
    }

    SelectSetting friendColorMode = new SelectSetting("setting.tablist.friendcolormode.name", "setting.tablist.friendcolormode.desc")
            .value("Sync", "Custom").selected("Sync");

    ColorSetting friendColor = new ColorSetting("setting.tablist.friendcolor.name", "setting.tablist.friendcolor.desc")
            .setColor(0xAA_2ecc71)
            .visible(() -> friendColorMode.isSelected("Custom"));

    public TabList() {
        super("module.tablist.name", ModuleCategory.HUD);

        GroupSetting friendsGroup = new GroupSetting("group.tablist.friends.name", "group.tablist.friends.desc", false)
                .settings(friendColorMode, friendColor);

        setup(friendsGroup);
    }

    public int getFriendBackgroundColor() {
        if (friendColorMode.isSelected("Custom")) {
            return friendColor.getColor();
        }
        return 0xAA_2ecc71;
    }
}

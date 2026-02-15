package padej.soup.implement.features.modules.other;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.TextSetting;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.implement.events.render.TextFactoryEvent;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NameProtect extends Module {
    TextSetting nameSetting = new TextSetting(
            "setting.nameprotect.name.name",
            "setting.nameprotect.name.desc"
    ).setText("Protect").setMax(16);

    BooleanSetting friendsSetting = new BooleanSetting(
            "setting.nameprotect.friends.name",
            "setting.nameprotect.friends.desc"
    ).setValue(true);

    public NameProtect() {
        super("module.nameprotect.name", ModuleCategory.OTHER);
        GroupSetting protectionGroup = new GroupSetting("group.nameprotect.protection.name", "group.nameprotect.protection.desc", false)
                .settings(nameSetting, friendsSetting);
        setup(protectionGroup);
    }

    @EventHandler
    public void onTextFactory(TextFactoryEvent e) {
        e.replaceText(mc.getSession().getUsername(), nameSetting.getText());
        if (friendsSetting.isValue()) FriendUtils.getFriends().forEach(friend -> e.replaceText(friend.getName(), nameSetting.getText()));
    }
}

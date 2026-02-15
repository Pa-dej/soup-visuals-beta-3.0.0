package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.base.util.other.Instance;

public class ScoreBoard extends Module {

    public static ScoreBoard getInstance() {
        return Instance.get(ScoreBoard.class);
    }

    @Getter
    private final BooleanSetting showHeader = new BooleanSetting("setting.scoreboard.showheader.name", "setting.scoreboard.showheader.desc")
            .setValue(true);

    @Getter
    private final BooleanSetting darkenHeader = new BooleanSetting("setting.scoreboard.darkenheader.name", "setting.scoreboard.darkenheader.desc")
            .setValue(true).visible(showHeader::isValue);

    public ScoreBoard() {
        super("module.scoreboard.name", ModuleCategory.HUD);
        GroupSetting headerGroup = new GroupSetting("group.scoreboard.header.name", "group.scoreboard.header.desc", false)
                .settings(showHeader, darkenHeader);
        setup(headerGroup);
    }

}

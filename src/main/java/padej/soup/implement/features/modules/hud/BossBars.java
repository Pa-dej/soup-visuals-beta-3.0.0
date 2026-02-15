package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BossBars extends Module {

    public static BossBars getInstance() {
        return Instance.get(BossBars.class);
    }
    public BossBars() {
        super("module.bossbars.name", ModuleCategory.HUD);
    }

}

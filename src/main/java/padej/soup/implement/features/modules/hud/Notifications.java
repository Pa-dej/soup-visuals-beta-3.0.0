package padej.soup.implement.features.modules.hud;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.base.util.other.Instance;

public class Notifications extends Module {

    public static Notifications getInstance() {
        return Instance.get(Notifications.class);
    }

    public Notifications() {
        super("module.notifications.name", ModuleCategory.HUD);
        setup();
    }

}

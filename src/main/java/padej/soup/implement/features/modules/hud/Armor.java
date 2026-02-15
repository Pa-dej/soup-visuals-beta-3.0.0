package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Armor extends Module {

    public static Armor getInstance() {
        return Instance.get(Armor.class);
    }
    public Armor() {
        super("module.armor.name", ModuleCategory.HUD);
    }

}

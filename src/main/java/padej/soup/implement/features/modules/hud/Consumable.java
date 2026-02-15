package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiSelectSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Consumable extends Module {

    public static Consumable getInstance() {
        return Instance.get(Consumable.class);
    }

    MultiSelectSetting itemTypes = new MultiSelectSetting("setting.consumable.itemtypes.name", "setting.consumable.itemtypes.desc")
            .value("Snowball", "Egg", "Wind Charge", "Golden Apple", "Enchanted Golden Apple",
                   "Arrow", "Spectral Arrow", "Tipped Arrow", "Totem", "Chorus Fruit",
                   "Ender Pearl", "Firework Rocket", "Experience Bottle")
            .selected("Golden Apple", "Enchanted Golden Apple", "Totem", "Ender Pearl");

    SelectSetting layout = new SelectSetting("setting.consumable.layout.name", "setting.consumable.layout.desc")
            .value("Line", "Column", "Table")
            .selected("Line");

    BooleanSetting showCount = new BooleanSetting("setting.consumable.showcount.name", "setting.consumable.showcount.desc")
            .setValue(true);

    ValueSetting scale = new ValueSetting("setting.consumable.scale.name", "setting.consumable.scale.desc")
            .setValue(1.0F).range(0.5F, 2.0F);

    BooleanSetting showBackground = new BooleanSetting("setting.consumable.showbackground.name", "setting.consumable.showbackground.desc")
            .setValue(true);

    public Consumable() {
        super("module.consumable.name", ModuleCategory.HUD);

        GroupSetting itemGroup = new GroupSetting("group.consumable.items.name", "group.consumable.items.desc", false)
                .settings(itemTypes);
        GroupSetting displayGroup = new GroupSetting("group.consumable.display.name", "group.consumable.display.desc", false)
                .settings(layout, showCount, scale, showBackground);

        setup(itemGroup, displayGroup);
    }
}

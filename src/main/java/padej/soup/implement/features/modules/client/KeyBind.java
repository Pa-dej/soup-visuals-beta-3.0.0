package padej.soup.implement.features.modules.client;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BindSetting;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.files.MenuBindFile;

import java.io.File;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KeyBind extends Module {
    private static final MenuBindFile menuBindFile = new MenuBindFile();

    static {
        try {
            File soupApiDir = new File("./soupapi/files/");
            menuBindFile.loadFromFile(soupApiDir);
            LoggerUtil.info("Loaded menuBind from file: " + menuBindFile.getMenuKey());
        } catch (Exception e) {
            LoggerUtil.error("Failed to load menuBind in static block: " + e.getMessage());
        }
    }

    public static KeyBind getInstance() {
        return Instance.get(KeyBind.class);
    }

    public final BindSetting openMenuSetting = new BindSetting("setting.keybind.openmenu.name", "setting.keybind.openmenu.desc") {
        @Override
        public int getKey() {
            return menuBindFile.getMenuKey();
        }

        @Override
        public final BindSetting setKey(int key) {
            super.setKey(key);
            menuBindFile.setMenuKey(key);
            try {
                File soupApiDir = new File("./soupapi/files/");
                menuBindFile.saveToFile(soupApiDir);
            } catch (Exception e) {
                LoggerUtil.error("Failed save bind: " + e.getMessage());
            }
            return this;
        }
    };

    public KeyBind() {
        super("module.keybind.name", ModuleCategory.CLIENT, false);
        openMenuSetting.setSaveToConfig(false);
        setup(openMenuSetting);
    }

    public int getMenuKey() {
        return menuBindFile.getMenuKey();
    }

    public static void reloadGlobalSettings() {
        try {
            File soupApiDir = new File("./soupapi/files/");
            menuBindFile.loadFromFile(soupApiDir);
            LoggerUtil.info("Reloaded global menuBind setting from file");
        } catch (Exception e) {
            LoggerUtil.error("Failed to reload menuBind: " + e.getMessage());
        }
    }
}

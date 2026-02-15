package padej.soup.api.feature.module;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import padej.soup.api.event.EventManager;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.feature.module.setting.SettingRepository;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.QuickImports;
import padej.soup.core.Main;
import padej.soup.implement.features.draggables.Notifications;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;
import padej.soup.api.feature.module.setting.implement.GroupSetting;

import java.util.function.Consumer;

@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Module extends SettingRepository implements QuickImports {
    String name;
    String visibleName;
    ModuleCategory category;
    boolean showEnable;
    boolean canBind;
    Animation animation = new DecelerateAnimation().setMs(150).setValue(1);

    public Module(String name, ModuleCategory category) {
        this.name = name;
        this.category = category;
        this.visibleName = name;
        this.showEnable = true;
        this.canBind = true;
        initializeModule();
    }

    public Module(String name, ModuleCategory category, boolean showEnable) {
        this.name = name;
        this.category = category;
        this.visibleName = name;
        this.showEnable = showEnable;
        this.canBind = true;
        initializeModule();
    }

    public Module(String name, ModuleCategory category, boolean showEnable, boolean canBind) {
        this.name = name;
        this.category = category;
        this.visibleName = name;
        this.showEnable = showEnable;
        this.canBind = canBind;
        initializeModule();
    }

    public Module(String name, String visibleName, ModuleCategory category) {
        this.name = name;
        this.visibleName = visibleName;
        this.category = category;
        this.showEnable = true;
        this.canBind = true;
        initializeModule();
    }

    public Module(String name, String visibleName, ModuleCategory category, boolean showEnable) {
        this.name = name;
        this.visibleName = visibleName;
        this.category = category;
        this.showEnable = showEnable;
        this.canBind = true;
        initializeModule();
    }

    public Module(String name, String visibleName, ModuleCategory category, boolean showEnable, boolean canBind) {
        this.name = name;
        this.visibleName = visibleName;
        this.category = category;
        this.showEnable = showEnable;
        this.canBind = canBind;
        initializeModule();
    }

    @NonFinal
    int key = GLFW.GLFW_KEY_UNKNOWN, type = 1;

    @NonFinal
    public boolean state;

    @NonFinal
    public boolean expanded = false;

    @Setter
    private static Consumer<Module> globalStateChangeListener;

    public void switchState() {
        setState(!state);
    }

    public void setState(boolean state) {
        animation.setDirection(state ? Direction.FORWARDS : Direction.BACKWARDS);
        if (state != this.state) {
            this.state = state;
            handleStateChange();
            notifyStateChange();
        }
    }

    private void notifyStateChange() {
        if (globalStateChangeListener != null) {
            globalStateChangeListener.accept(this);
        }
    }

    public void setKey(int key) {
        if (this.key != key) {
            this.key = key;
            notifyStateChange();
        }
    }

    public void setStateSilent(boolean state) {
        animation.setDirection(state ? Direction.FORWARDS : Direction.BACKWARDS);
        if (state != this.state) {
            this.state = state;
            toggleSilent(isEnabled());
        }
    }

    private void handleStateChange() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && mc.world != null) {
            String localizedName = getLocalizedName();
            if (state) {
                String message = LocalizationManager.getInstance().getFormatted("notification.module.enabled",
                    Formatting.GREEN + localizedName + Formatting.RESET);
                Notifications.getInstance().addList(message, 2000, SoundManager.ENABLE_MODULE);
                activate();
            } else {
                String message = LocalizationManager.getInstance().getFormatted("notification.module.disabled",
                    Formatting.RED + localizedName + Formatting.RESET);
                Notifications.getInstance().addList(message, 2000, SoundManager.DISABLE_MODULE);
                deactivate();
            }
        }
        toggleSilent(isEnabled());
    }

    private void toggleSilent(boolean activate) {
        EventManager eventManager = Main.getInstance().getEventManager();
        if (activate) {
            eventManager.register(this);
        } else {
            eventManager.unregister(this);
        }
    }

    private void initializeModule() {
        if (!showEnable) {
            toggleSilent(true);
        }
    }

    public boolean isEnabled() {
        return !showEnable || state;
    }

    public boolean isVisible() {
        return true;
    }

    public void activate() {
    }

    public void deactivate() {
    }

    @Override
    public final void setup(Setting... settings) {
        String moduleContext = extractModuleContext(name);

        for (Setting setting : settings) {
            setModuleContextRecursive(setting, moduleContext);
        }
        super.setup(settings);
    }

    private String extractModuleContext(String moduleName) {
        if (moduleName != null && moduleName.startsWith("module.") && moduleName.endsWith(".name")) {
            String withoutPrefix = moduleName.substring(7);
            return withoutPrefix.substring(0, withoutPrefix.length() - 5);
        }
        return moduleName;
    }

    private void setModuleContextRecursive(Setting setting, String moduleName) {
        setting.setModuleContext(moduleName);

        if (setting instanceof GroupSetting group) {
            for (Setting subSetting : group.getSubSettings()) {
                setModuleContextRecursive(subSetting, moduleName);
            }
        }
    }

    public String getVisibleName() {
        String translated = LocalizationManager.getInstance().get(visibleName);
        return translated.equals(visibleName) ? visibleName : translated;
    }

    @Deprecated
    public String getLocalizedName() {
        return getVisibleName();
    }

    public String getDescription() {
        return ModuleDescription.getDescription(this);
    }

    public String getVisibleNameKey() {
        return visibleName;
    }

    public String getIdentifier() {
        return extractModuleContext(name);
    }
}

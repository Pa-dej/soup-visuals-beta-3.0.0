package padej.soup.api.feature.module.setting.implement;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.system.localization.LocalizationManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

@Getter
@Setter
@Accessors(chain = true)
public class GroupSetting extends Setting {
    private boolean value;
    private Boolean defaultValue;
    private boolean checkbox = true;
    private List<Setting> subSettings = new ArrayList<>();

    public GroupSetting(String name, String description) {
        super(name, description);
    }

    public GroupSetting(String name, String description, boolean checkbox) {
        super(name, description);
        this.checkbox = checkbox;
    }

    public GroupSetting settings(Setting... setting) {
        subSettings.addAll(Arrays.asList(setting));
        return this;
    }

    public GroupSetting visible(Supplier<Boolean> visible) {
        setVisible(visible);
        return this;
    }

    @Override
    public String getName() {
        String nameKey = getNameKey();

        if (nameKey.contains(".")) {
            String translated = LocalizationManager.getInstance().get(nameKey);
            return translated.equals(nameKey) ? nameKey : translated;
        }

        String moduleContext = getModuleContext();
        if (moduleContext != null && !moduleContext.isEmpty()) {
            String autoKey = "group." + moduleContext.toLowerCase().replace(" ", "") + "." +
                    nameKey.toLowerCase().replace(" ", "") + ".name";
            String translated = LocalizationManager.getInstance().get(autoKey);
            return translated.equals(autoKey) ? nameKey : translated;
        }

        String translated = LocalizationManager.getInstance().get(nameKey);
        return translated.equals(nameKey) ? nameKey : translated;
    }

    @Override
    public String getDescription() {
        String descriptionKey = getDescriptionKey();
        if (descriptionKey == null || descriptionKey.isEmpty()) {
            return "";
        }

        if (descriptionKey.contains(".")) {
            String translated = LocalizationManager.getInstance().get(descriptionKey);
            return translated.equals(descriptionKey) ? descriptionKey : translated;
        }

        String moduleContext = getModuleContext();
        if (moduleContext != null && !moduleContext.isEmpty()) {
            String autoKey = "group." + moduleContext.toLowerCase().replace(" ", "") + "." +
                    descriptionKey.toLowerCase().replace(" ", "") + ".desc";
            String translated = LocalizationManager.getInstance().get(autoKey);
            return translated.equals(autoKey) ? descriptionKey : translated;
        }

        String translated = LocalizationManager.getInstance().get(descriptionKey);
        return translated.equals(descriptionKey) ? descriptionKey : translated;
    }

    public GroupSetting setValue(boolean value) {
        if (defaultValue == null) {
            defaultValue = value;
        }
        this.value = value;
        notifyChange();
        return this;
    }

    @Override
    public boolean isModified() {
        if (defaultValue != null && this.value != defaultValue) {
            return true;
        }

        for (Setting subSetting : subSettings) {
            if (subSetting.isModified()) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void reset() {
        if (defaultValue != null) {
            this.value = defaultValue;
        }

        for (Setting subSetting : subSettings) {
            subSetting.reset();
        }
    }
}
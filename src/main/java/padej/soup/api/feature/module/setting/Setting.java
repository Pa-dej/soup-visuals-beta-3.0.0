package padej.soup.api.feature.module.setting;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.system.localization.LocalizationManager;

import java.util.function.Consumer;
import java.util.function.Supplier;

@Getter
public class Setting {

    private final String nameKey;
    private final String descriptionKey;
    @Setter
    private String moduleContext;
    @Setter
    private Supplier<Boolean> visible;
    @Setter
    private static Consumer<Setting> globalChangeListener;
    @Setter
    private boolean saveToConfig = true;

    public Setting(String nameKey) {
        this.nameKey = nameKey;
        this.descriptionKey = null;
    }

    public Setting(String nameKey, String descriptionKey) {
        this.nameKey = nameKey;
        this.descriptionKey = descriptionKey;
    }

    public boolean isVisible() {
        return visible == null || visible.get();
    }

    public String getName() {
        if (nameKey.contains(".")) {
            String translated = LocalizationManager.getInstance().get(nameKey);
            return translated.equals(nameKey) ? nameKey : translated;
        }

        if (moduleContext != null && !moduleContext.isEmpty()) {
            String autoKey = "setting." + moduleContext.toLowerCase().replace(" ", "") + "." +
                    nameKey.toLowerCase().replace(" ", "") + ".name";
            String translated = LocalizationManager.getInstance().get(autoKey);
            return translated.equals(autoKey) ? nameKey : translated;
        }

        String translated = LocalizationManager.getInstance().get(nameKey);
        return translated.equals(nameKey) ? nameKey : translated;
    }

    public String getDescription() {
        if (descriptionKey == null || descriptionKey.isEmpty()) {
            return "";
        }

        if (descriptionKey.contains(".")) {
            String translated = LocalizationManager.getInstance().get(descriptionKey);
            return translated.equals(descriptionKey) ? descriptionKey : translated;
        }

        if (moduleContext != null && !moduleContext.isEmpty()) {
            String autoKey = "setting." + moduleContext.toLowerCase().replace(" ", "") + "." +
                    descriptionKey.toLowerCase().replace(" ", "") + ".desc";
            String translated = LocalizationManager.getInstance().get(autoKey);
            return translated.equals(autoKey) ? descriptionKey : translated;
        }

        String translated = LocalizationManager.getInstance().get(descriptionKey);
        return translated.equals(descriptionKey) ? descriptionKey : translated;
    }

    @Deprecated
    public String getLocalizedName() {
        return getName();
    }

    @Deprecated
    public String getLocalizedDescription() {
        return getDescription();
    }

    public boolean isModified() {
        return false;
    }

    public void reset() {
    }

    protected void notifyChange() {
        if (globalChangeListener != null) {
            globalChangeListener.accept(this);
        }
    }
}

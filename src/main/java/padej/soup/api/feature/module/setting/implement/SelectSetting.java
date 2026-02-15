package padej.soup.api.feature.module.setting.implement;

import lombok.Getter;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.base.util.logger.LoggerUtil;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Getter
public class SelectSetting extends Setting {
    private String selected;
    private List<String> list;
    private Consumer<String> onChangeCallback;
    private String defaultSelected;

    public SelectSetting(String name, String description) {
        super(name, description);
    }

    public SelectSetting value(String... values) {
        List<String> list = Arrays.asList(values);

        selected = list.getFirst();
        this.list = list;

        return this;
    }

    public SelectSetting visible(Supplier<Boolean> visible) {
        setVisible(visible);
        return this;
    }

    public SelectSetting selected(String string) {
        if (defaultSelected == null) {
            defaultSelected = string;
        }
        this.selected = string;
        return this;
    }

    public boolean isSelected(String name) {
        return selected.equalsIgnoreCase(name);
    }

    public SelectSetting onChange(Consumer<String> callback) {
        this.onChangeCallback = callback;
        return this;
    }

    public void setSelected(String newSelected) {
        boolean changed = selected == null || !selected.equals(newSelected);

        if (changed && selected != null) {
            if ("Fix Type".equals(this.getName())) {
                LoggerUtil.protectedInfo("Fix type changed from " + selected + " to " + newSelected);
            }
        }
        this.selected = newSelected;

        if (changed) {
            notifyChange();
            if (onChangeCallback != null) {
                onChangeCallback.accept(newSelected);
            }
        }
    }

    public String getSelectedLocalized() {
        if (selected == null) return null;
        return localizeOption(selected);
    }

    public List<String> getListLocalized() {
        if (list == null) return null;
        return list.stream()
                .map(this::localizeOption)
                .collect(Collectors.toList());
    }

    private String localizeOption(String option) {
        String key = "select.option." + option.toLowerCase().replace(" ", "");
        String localized = LocalizationManager.getInstance().get(key);
        return localized.equals(key) ? option : localized;
    }

    @Override
    public boolean isModified() {
        if (defaultSelected == null) {
            return false;
        }
        if (selected == null) {
            return defaultSelected != null;
        }
        return !selected.equals(defaultSelected);
    }

    @Override
    public void reset() {
        if (defaultSelected != null) {
            setSelected(defaultSelected);
        }
    }

}

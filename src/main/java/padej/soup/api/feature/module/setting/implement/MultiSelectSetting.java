package padej.soup.api.feature.module.setting.implement;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.system.localization.LocalizationManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Getter
@Setter
public class MultiSelectSetting extends Setting {
    private List<String> list, selected = new ArrayList<>();
    private List<String> defaultSelected;

    public MultiSelectSetting(String name, String description) {
        super(name, description);
    }

    public MultiSelectSetting value(String... settings) {
        list = Arrays.asList(settings);
        return this;
    }

    public MultiSelectSetting selected(String... settings) {
        if (defaultSelected == null) {
            defaultSelected = new ArrayList<>(Arrays.asList(settings));
        }
        selected = new ArrayList<>(Arrays.asList(settings));
        notifyChange();
        return this;
    }

    public MultiSelectSetting visible(Supplier<Boolean> visible) {
        setVisible(visible);
        return this;
    }

    public boolean isSelected(String name) {
        return selected.contains(name);
    }

    public List<String> getListLocalized() {
        if (list == null) return null;
        return list.stream()
                .map(this::localizeOption)
                .collect(Collectors.toList());
    }

    public List<String> getSelectedLocalized() {
        if (selected == null) return null;
        return selected.stream()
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
        if (selected.size() != defaultSelected.size()) {
            return true;
        }
        return !selected.containsAll(defaultSelected) || !defaultSelected.containsAll(selected);
    }

    @Override
    public void reset() {
        if (defaultSelected != null) {
            selected = new ArrayList<>(defaultSelected);
        }
    }
}

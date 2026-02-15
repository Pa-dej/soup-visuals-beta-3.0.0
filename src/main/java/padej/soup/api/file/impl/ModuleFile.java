package padej.soup.api.file.impl;

import com.google.gson.*;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.feature.draggable.DraggableRepository;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleRepository;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.file.ClientFile;
import padej.soup.api.file.exception.FileLoadException;
import padej.soup.api.file.exception.FileSaveException;
import padej.soup.core.Main;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ModuleFile extends ClientFile {
    Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    ModuleRepository moduleRepository;
    DraggableRepository draggableRepository;

    public ModuleFile(ModuleRepository moduleRepository, DraggableRepository draggableRepository) {
        super("moduleSettings");
        this.moduleRepository = moduleRepository;
        this.draggableRepository = draggableRepository;
    }

    private String getCurrentConfigName() {
        CurrentConfigFile currentConfigFile = getCurrentConfigFile();
        String configName = null;

        if (currentConfigFile != null && currentConfigFile.hasCurrentConfig()) {
            configName = currentConfigFile.getCurrentConfigName();
        }

        if (configName != null) {
            File configDir = new File(Main.getInstance()
                    .getClientInfoProvider().configsDir(), "config");
            File configFile = new File(configDir, configName + ".soup");
            if (configFile.exists()) {
                return configName;
            }
        }

        String firstAvailableConfig = findFirstAvailableConfig();
        if (firstAvailableConfig != null) {
            if (currentConfigFile != null) {
                currentConfigFile.setCurrentConfigName(firstAvailableConfig);
                try {
                    currentConfigFile.saveToFile(Main.getInstance()
                            .getClientInfoProvider().filesDir());
                } catch (FileSaveException e) {
                }
            }
            return firstAvailableConfig;
        }

        return "default";
    }

    private String findFirstAvailableConfig() {
        try {
            File configDir = new File(Main.getInstance()
                    .getClientInfoProvider().configsDir(), "config");
            if (!configDir.exists()) {
                return null;
            }

            File[] configFiles = configDir.listFiles((dir, name) -> name.endsWith(".soup"));
            if (configFiles != null && configFiles.length > 0) {
                String fileName = configFiles[0].getName();
                return fileName.substring(0, fileName.length() - 5);
            }
        } catch (Exception e) {
        }
        return null;
    }

    private CurrentConfigFile getCurrentConfigFile() {
        try {
            return Main.getInstance().getFileRepository()
                    .getClientFiles().stream()
                    .filter(file -> file instanceof CurrentConfigFile)
                    .map(file -> (CurrentConfigFile) file)
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void saveToFile(File path) throws FileSaveException {
        String configName = getCurrentConfigName();
        saveToFile(new File(path, "config"), configName + ".soup");
    }

    @Override
    public void loadFromFile(File path) throws FileLoadException {
        String configName = getCurrentConfigName();
        loadFromFile(new File(path, "config"), configName + ".soup");
    }

    @Override
    public void saveToFile(File path, String fileName) throws FileSaveException {
        JsonObject functionObject = createJsonObjectFromModules();
        File file = new File(path, fileName);
        writeJsonToFile(functionObject, file);
        super.saveToFile(path, fileName);
    }

    @Override
    public void loadFromFile(File path, String fileName) throws FileLoadException {
        File file = new File(path, fileName);

        if (!file.exists()) {
            try {
                if (!file.getParentFile().exists()) {
                    file.getParentFile().mkdirs();
                }

                JsonObject defaultConfig = createJsonObjectFromModules();
                writeJsonToFile(defaultConfig, file);
            } catch (FileSaveException e) {
                throw new FileLoadException("Failed to create default config file", e);
            }
        }

        JsonObject functionObject = readJsonFromFile(file);
        if (functionObject != null) {
            updateModulesFromJsonObject(functionObject);
        }
        super.loadFromFile(path, fileName);
    }

    private JsonObject createJsonObjectFromModules() {
        JsonObject functionObject = new JsonObject();
        for (Module module : moduleRepository.modules()) {
            JsonObject moduleObject = new JsonObject();
            moduleObject.addProperty("expande", module.isExpanded());
            moduleObject.addProperty("bind", module.getKey());
            moduleObject.addProperty("state", module.isState());
            module.settings().forEach(setting -> addSettingToJsonObject(moduleObject, setting));
            functionObject.add(module.getIdentifier().toLowerCase(), moduleObject);
        }

        for (AbstractDraggable draggable : draggableRepository.draggable()) {
            String key = draggable.getName().toLowerCase();
            JsonObject moduleObject = functionObject.has(key) ?
                functionObject.getAsJsonObject(key) : new JsonObject();

            moduleObject.addProperty("posX", draggable.getX());
            moduleObject.addProperty("posY", draggable.getY());
            functionObject.add(key, moduleObject);
        }

        return functionObject;
    }

    private void addSettingToJsonObject(JsonObject moduleObject, Setting setting) {
        if (setting instanceof BooleanSetting booleanSetting) {
            moduleObject.addProperty(setting.getNameKey(), booleanSetting.isValue());
        }
        if (setting instanceof ValueSetting valueSetting) {
            moduleObject.addProperty(setting.getNameKey(), valueSetting.getValue());
        }
        if (setting instanceof ColorSetting colorSetting) {
            moduleObject.addProperty(setting.getNameKey(), colorSetting.getColor());
        }
        if (setting instanceof BindSetting bindSetting) {
            moduleObject.addProperty(setting.getNameKey(), bindSetting.getKey());
        }
        if (setting instanceof TextSetting textSetting) {
            moduleObject.addProperty(setting.getNameKey(), textSetting.getText());
        }
        if (setting instanceof SelectSetting selectSetting) {
            moduleObject.addProperty(setting.getNameKey(), selectSetting.getSelected());
        }
        if (setting instanceof MultiSelectSetting multiSelectSetting) {
            List<String> selected = multiSelectSetting.getSelected();
            String selectedAsString = String.join(",", selected);
            moduleObject.addProperty(setting.getNameKey(), selectedAsString);
        }
        if (setting instanceof MultiColorSetting multiColorSetting) {
            JsonObject multiColorObject = new JsonObject();
            multiColorObject.addProperty("selectedColorIndex", multiColorSetting.getSelectedColorIndex());

            JsonArray colorsArray = new JsonArray();
            for (ColorSetting colorSetting : multiColorSetting.getAllColors()) {
                colorsArray.add(colorSetting.getColor());
            }
            multiColorObject.add("colors", colorsArray);
            moduleObject.add(setting.getNameKey(), multiColorObject);
        }
        if (setting instanceof GroupSetting groupSetting) {
            JsonObject groupObject = new JsonObject();
            groupObject.addProperty("state", groupSetting.isValue());
            for (Setting subSetting : groupSetting.getSubSettings()) {
                addSettingToJsonObject(groupObject, subSetting);
            }
            moduleObject.add(setting.getNameKey(), groupObject);
        }
    }

    private void writeJsonToFile(JsonObject functionObject, File file) throws FileSaveException {
        try (FileWriter writer = new FileWriter(file)) {
            GSON.toJson(functionObject, writer);
        } catch (IOException e) {
            throw new FileSaveException("Failed to save module to file", e);
        }
    }

    private JsonObject readJsonFromFile(File file) throws FileLoadException {
        try (FileReader reader = new FileReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new FileLoadException("Failed to load module from file", e);
        } catch (JsonSyntaxException | JsonIOException e) {
            throw new FileLoadException("Failed to parse JSON from file", e);
        }
    }

    private void updateModulesFromJsonObject(JsonObject functionObject) {
        for (Module module : moduleRepository.modules()) {
            JsonObject moduleObject = functionObject.getAsJsonObject(module.getIdentifier().toLowerCase());
            if (moduleObject == null) continue;

            if (moduleObject.has("expande")) {
                module.setExpanded(moduleObject.get("expande").getAsBoolean());
            }

            if (moduleObject.has("bind")) {
                module.setKey(moduleObject.get("bind").getAsInt());
            }

            if (moduleObject.has("state")) {
                module.setStateSilent(moduleObject.get("state").getAsBoolean());
            }
            module.settings().forEach(setting -> updateSettingFromJsonObject(moduleObject, setting));
        }

        for (AbstractDraggable draggable : draggableRepository.draggable()) {
            JsonObject draggableObject = functionObject.getAsJsonObject(draggable.getName().toLowerCase());
            if (draggableObject == null) continue;

            if (draggableObject.has("posX") && draggableObject.has("posY")) {
                draggable.setX(draggableObject.get("posX").getAsInt());
                draggable.setY(draggableObject.get("posY").getAsInt());
            }
        }
    }

    private void updateSettingFromJsonObject(JsonObject moduleObject, Setting setting) {
        JsonElement settingElement = moduleObject.get(setting.getNameKey());
        if (settingElement == null || settingElement.isJsonNull()) return;

        if (setting instanceof BooleanSetting booleanSetting) {
            booleanSetting.setValue(settingElement.getAsBoolean());
        }
        if (setting instanceof ValueSetting valueSetting) {
            valueSetting.setValue(settingElement.getAsFloat());
        }
        if (setting instanceof ColorSetting colorSetting) {
            colorSetting.setColor(settingElement.getAsInt());
        }
        if (setting instanceof BindSetting bindSetting) {
            bindSetting.setKey(settingElement.getAsInt());
        }
        if (setting instanceof TextSetting textSetting) {
            textSetting.setText(settingElement.getAsString());
        }
        if (setting instanceof SelectSetting selectSetting) {
            selectSetting.setSelected(settingElement.getAsString());
        }
        if (setting instanceof MultiSelectSetting multiSelectSetting) {
            String asString = settingElement.getAsString();
            List<String> selectedList = new ArrayList<>(Arrays.asList(asString.split(",")));
            selectedList.removeIf(s -> !multiSelectSetting.getList().contains(s));
            multiSelectSetting.setSelected(selectedList);
        }
        if (setting instanceof MultiColorSetting multiColorSetting) {
            JsonObject multiColorObject = settingElement.getAsJsonObject();

            if (multiColorObject.has("selectedColorIndex")) {
                multiColorSetting.setSelectedColorIndex(multiColorObject.get("selectedColorIndex").getAsInt());
            }

            if (multiColorObject.has("colors")) {
                JsonArray colorsArray = multiColorObject.getAsJsonArray("colors");
                List<ColorSetting> colorSettings = multiColorSetting.getAllColors();

                for (int i = 0; i < Math.min(colorsArray.size(), colorSettings.size()); i++) {
                    ColorSetting colorSetting = colorSettings.get(i);
                    int colorValue = colorsArray.get(i).getAsInt();
                    colorSetting.setColor(colorValue);
                }
            }
        }
        if (setting instanceof GroupSetting groupSetting) {
            JsonObject groupObject = settingElement.getAsJsonObject();

            if (groupObject.has("state")) {
                groupSetting.setValue(groupObject.get("state").getAsBoolean());
            }
            for (Setting subSetting : groupSetting.getSubSettings()) {
                updateSettingFromJsonObject(groupObject, subSetting);
            }
        }
    }

    public void resetAllSettingsToDefaults() {
        for (Module module : moduleRepository.modules()) {
            module.setState(false);
            module.setExpanded(false);
            module.setKey(org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN);

            for (Setting setting : module.settings()) {
                resetSettingToDefault(setting);
            }
        }

    }

    private void resetSettingToDefault(Setting setting) {
        setting.reset();

        if (setting instanceof GroupSetting groupSetting) {
            for (Setting subSetting : groupSetting.getSubSettings()) {
                resetSettingToDefault(subSetting);
            }
        }
    }
}

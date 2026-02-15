package padej.soup.api.repository.config;

import com.google.gson.*;
import lombok.Getter;
import lombok.Setter;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.feature.draggable.DraggableRepository;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleRepository;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.base.util.logger.LoggerUtil;
import net.minecraft.client.MinecraftClient;
import org.jetbrains.annotations.NotNull;
import padej.soup.implement.features.modules.client.KeyBind;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@SuppressWarnings("ResultOfMethodCallIgnored")
public class ConfigManager {
    public static final String CONFIG_FOLDER_NAME = "SoupAPI";
    public static final File MAIN_FOLDER = new File(MinecraftClient.getInstance().runDirectory, CONFIG_FOLDER_NAME);
    public static final File CONFIGS_FOLDER = new File(MAIN_FOLDER, "configs");
    public static final File TEMP_FOLDER = new File(MAIN_FOLDER, "temp");
    public static final File FILES_FOLDER = new File(MinecraftClient.getInstance().runDirectory, "soupapi/files");

    @Getter
    @Setter
    private File currentConfig = null;

    @Getter
    private static boolean firstLaunch = false;

    private final ModuleRepository moduleRepository;
    private DraggableRepository draggableRepository;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private final ScheduledExecutorService autoSaveScheduler = Executors.newSingleThreadScheduledExecutor();
    private volatile long lastChangeTime = 0;
    private volatile boolean isLoadingConfig = false;
    private static final long SAVE_DELAY_MS = 1000;

    public ConfigManager(ModuleRepository moduleRepository) {
        this.moduleRepository = moduleRepository;
        firstLaunch = !MAIN_FOLDER.exists();
        createDirs(MAIN_FOLDER, CONFIGS_FOLDER, TEMP_FOLDER);

        Setting.setGlobalChangeListener(setting -> {
            if (!isLoadingConfig) {
                scheduleSave();
            }
        });

        Module.setGlobalStateChangeListener(module -> {
            if (!isLoadingConfig) {
                scheduleSave();
            }
        });

        autoSaveScheduler.scheduleWithFixedDelay(() -> {
            if (!isLoadingConfig && lastChangeTime > 0) {
                long timeSinceLastChange = System.currentTimeMillis() - lastChangeTime;
                if (timeSinceLastChange >= SAVE_DELAY_MS) {
                    try {
                        saveCurrentActiveConfig();
                        lastChangeTime = 0;
                    } catch (Exception e) {
                        LoggerUtil.error("Failed to auto-save config", e);
                    }
                }
            }
        }, 200, 200, TimeUnit.MILLISECONDS);
    }

    private void createDirs(File... dirs) {
        for (File dir : dirs) {
            if (!dir.exists()) {
                dir.mkdirs();
            }
        }
    }

    public void setDraggableRepository(DraggableRepository draggableRepository) {
        this.draggableRepository = draggableRepository;
    }

    public static @NotNull String getConfigDate(String name) {
        File file = new File(CONFIGS_FOLDER, name + ".soup");
        if (!file.exists()) {
            return "none";
        }
        return new SimpleDateFormat("dd MMM yyyy HH:mm").format(new Date(file.lastModified()));
    }

    public void scheduleSave() {
        lastChangeTime = System.currentTimeMillis();
    }

    private void saveCurrentActiveConfig() {
        if (currentConfig != null && currentConfig.exists()) {
            save(currentConfig);
            LoggerUtil.info("Auto-saved config: " + currentConfig.getName());
        }
    }

    public void load(String name) {
        File file = new File(CONFIGS_FOLDER, name + ".soup");
        if (!file.exists()) {
            LoggerUtil.warn("Config " + name + " does not exist!");
            return;
        }

        if (currentConfig != null) {
            save(currentConfig);
        }

        isLoadingConfig = true;
        try {
            onUnload();
            load(file);
            onLoad();
        } finally {
            isLoadingConfig = false;
        }
    }

    public void loadBinds(String name) {
        File file = new File(CONFIGS_FOLDER, name + ".soup");
        if (!file.exists()) {
            LoggerUtil.warn("Config " + name + " does not exist!");
            return;
        }

        if (currentConfig != null) {
            save(currentConfig);
        }

        loadBinds(file);
        saveCurrentConfig();
    }

    private void loadBinds(@NotNull File config) {
        if (!config.exists()) {
            save(config);
        }

        try (FileReader reader = new FileReader(config, StandardCharsets.UTF_8)) {
            JsonObject rootObject = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray modules = rootObject.getAsJsonArray("Modules");

            if (modules != null) {
                for (JsonElement element : modules) {
                    parseBinds(element.getAsJsonObject());
                }
            }

            LoggerUtil.info("Loaded binds from config: " + config.getName());
        } catch (IOException e) {
            LoggerUtil.error("Failed to load binds", e);
        }
    }

    public void loadModuleOnly(String name, Module module) {
        File file = new File(CONFIGS_FOLDER, name + ".soup");
        if (!file.exists()) {
            LoggerUtil.warn("Config " + name + " does not exist!");
            return;
        }

        if (module.isEnabled()) {
            module.setState(false);
        }

        loadModuleOnly(file, module);

        if (module.isEnabled()) {
            module.setState(true);
        }
    }

    private void load(@NotNull File config) {
        if (!config.exists()) {
            save(config);
        }

        isLoadingConfig = true;
        try {
            try (FileReader reader = new FileReader(config, StandardCharsets.UTF_8)) {
                JsonObject rootObject = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray modules = rootObject.getAsJsonArray("Modules");

                if (modules != null) {
                    for (JsonElement element : modules) {
                        parseModule(element.getAsJsonObject());
                    }
                }

                if (draggableRepository != null) {
                    JsonArray draggables = rootObject.getAsJsonArray("Draggables");
                    if (draggables != null) {
                        for (JsonElement element : draggables) {
                            parseDraggable(element.getAsJsonObject());
                        }
                    }
                }

                LoggerUtil.info("Loaded config: " + config.getName());
            } catch (Exception e) {
                LoggerUtil.error("Failed to load config", e);
            }

            currentConfig = config;
            saveCurrentConfig();

            onLoad();
        } finally {
            isLoadingConfig = false;
        }
    }

    private void loadModuleOnly(@NotNull File config, Module module) {
        try (FileReader reader = new FileReader(config, StandardCharsets.UTF_8)) {
            JsonObject rootObject = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray modules = rootObject.getAsJsonArray("Modules");

            if (modules != null) {
                for (JsonElement element : modules) {
                    JsonObject moduleObject = element.getAsJsonObject();
                    Module loadedModule = moduleRepository.modules().stream()
                            .filter(m -> moduleObject.has(m.getIdentifier()))
                            .findFirst()
                            .orElse(null);

                    if (loadedModule != null && Objects.equals(module.getIdentifier(), loadedModule.getIdentifier())) {
                        parseModule(moduleObject);
                    }
                }
            }

            LoggerUtil.info("Loaded module " + module.getIdentifier() + " from " + config.getName());
        } catch (IOException e) {
            LoggerUtil.error("Failed to load module", e);
        }
    }

    public void save(String name) {
        File file = new File(CONFIGS_FOLDER, name + ".soup");
        if (file.exists()) {
            file.delete();
        }
        save(file);
    }

    public void save(@NotNull File config) {
        try {
            if (!config.exists()) {
                config.createNewFile();
            }

            JsonObject rootObject = new JsonObject();
            rootObject.add("Modules", getModuleArray());

            if (draggableRepository != null) {
                rootObject.add("Draggables", getDraggableArray());
            }

            try (FileWriter writer = new FileWriter(config, StandardCharsets.UTF_8)) {
                gson.toJson(rootObject, writer);
            }
        } catch (IOException e) {
            LoggerUtil.error("Failed to save config", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void parseModule(@NotNull JsonObject object) throws NullPointerException {
        Module module = moduleRepository.modules().stream()
                .filter(m -> object.has(m.getIdentifier()))
                .findFirst()
                .orElse(null);

        if (module == null) {
            return;
        }

        JsonObject moduleObject = object.getAsJsonObject(module.getIdentifier());

        if (moduleObject.has("enabled")) {
            module.setStateSilent(moduleObject.get("enabled").getAsBoolean());
        }

        if (moduleObject.has("bind")) {
            module.setKey(moduleObject.get("bind").getAsInt());
        }

        for (Setting setting : module.settings()) {
            try {
                loadSetting(setting, moduleObject);
            } catch (Exception e) {
                LoggerUtil.error("[SoupAPI] Module: " + module.getIdentifier() + " Setting: " + setting.getNameKey() + " Error: ", e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void parseDraggable(@NotNull JsonObject object) throws NullPointerException {
        AbstractDraggable draggable = draggableRepository.draggable().stream()
                .filter(d -> object.has(d.getName()))
                .findFirst()
                .orElse(null);

        if (draggable == null) {
            return;
        }

        JsonObject draggableObject = object.getAsJsonObject(draggable.getName());

        if (draggableObject.has("x")) {
            draggable.setX(draggableObject.get("x").getAsInt());
        }

        if (draggableObject.has("y")) {
            draggable.setY(draggableObject.get("y").getAsInt());
        }
    }

    @SuppressWarnings("unchecked")
    private void parseBinds(@NotNull JsonObject object) throws NullPointerException {
        Module module = moduleRepository.modules().stream()
                .filter(m -> object.has(m.getName()))
                .findFirst()
                .orElse(null);

        if (module == null) {
            return;
        }

        JsonObject moduleObject = object.getAsJsonObject(module.getIdentifier());

        if (moduleObject.has("bind")) {
            module.setKey(moduleObject.get("bind").getAsInt());
        }
    }

    private void loadSetting(Setting setting, JsonObject moduleObject) {
        if (!setting.isSaveToConfig()) {
            return;
        }

        String key = setting.getNameKey();
        if (!moduleObject.has(key)) {
            return;
        }

        JsonElement element = moduleObject.get(key);

        if (setting instanceof BooleanSetting) {
            ((BooleanSetting) setting).setValue(element.getAsBoolean());
        } else if (setting instanceof ValueSetting) {
            ((ValueSetting) setting).setValue(element.getAsFloat());
        } else if (setting instanceof TextSetting) {
            String value = element.getAsString();
            value = value.replace("%%", " ").replace("++", "/");
            ((TextSetting) setting).setText(value);
        } else if (setting instanceof BindSetting) {
            ((BindSetting) setting).setKey(element.getAsInt());
        } else if (setting instanceof ColorSetting) {
            ((ColorSetting) setting).setColor(element.getAsInt());
        } else if (setting instanceof SelectSetting) {
            ((SelectSetting) setting).setSelected(element.getAsString());
        } else if (setting instanceof MultiSelectSetting) {
            String value = element.getAsString();
            List<String> selected = new ArrayList<>(Arrays.asList(value.split(",")));
            selected.removeIf(s -> !((MultiSelectSetting) setting).getList().contains(s));
            ((MultiSelectSetting) setting).setSelected(selected);
        } else if (setting instanceof MultiColorSetting) {
            MultiColorSetting multiColor = (MultiColorSetting) setting;

            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                int oldColor = element.getAsInt();
                if (multiColor.getColor1() != null) {
                    multiColor.getColor1().setColor(oldColor);
                }
                return;
            }

            JsonObject colorObject = element.getAsJsonObject();

            if (colorObject.has("selectedColorIndex")) {
                multiColor.setSelectedColorIndex(colorObject.get("selectedColorIndex").getAsInt());
            }

            if (colorObject.has("colors")) {
                JsonArray colorsArray = colorObject.getAsJsonArray("colors");
                List<ColorSetting> colorSettings = multiColor.getAllColors();

                for (int i = 0; i < Math.min(colorsArray.size(), colorSettings.size()); i++) {
                    colorSettings.get(i).setColor(colorsArray.get(i).getAsInt());
                }
            }
        } else if (setting instanceof GroupSetting) {
            JsonObject groupObject = element.getAsJsonObject();
            GroupSetting group = (GroupSetting) setting;

            if (groupObject.has("state")) {
                group.setValue(groupObject.get("state").getAsBoolean());
            }

            for (Setting subSetting : group.getSubSettings()) {
                loadSetting(subSetting, groupObject);
            }
        }
    }

    private @NotNull JsonArray getModuleArray() {
        JsonArray modulesArray = new JsonArray();
        for (Module module : moduleRepository.modules()) {
            modulesArray.add(getModuleObject(module));
        }
        return modulesArray;
    }

    private @NotNull JsonArray getDraggableArray() {
        JsonArray draggablesArray = new JsonArray();
        for (AbstractDraggable draggable : draggableRepository.draggable()) {
            draggablesArray.add(getDraggableObject(draggable));
        }
        return draggablesArray;
    }

    private @NotNull JsonObject getDraggableObject(@NotNull AbstractDraggable draggable) {
        JsonObject draggableContainer = new JsonObject();
        JsonObject draggableData = new JsonObject();

        draggableData.addProperty("x", draggable.getX());
        draggableData.addProperty("y", draggable.getY());

        draggableContainer.add(draggable.getName(), draggableData);
        return draggableContainer;
    }

    private @NotNull JsonObject getModuleObject(@NotNull Module module) {
        JsonObject moduleContainer = new JsonObject();
        JsonObject moduleData = new JsonObject();

        moduleData.addProperty("enabled", module.isState());
        moduleData.addProperty("bind", module.getKey());

        for (Setting setting : module.settings()) {
            saveSetting(setting, moduleData);
        }

        moduleContainer.add(module.getIdentifier(), moduleData);
        return moduleContainer;
    }

    private void saveSetting(Setting setting, JsonObject moduleData) {
        if (!setting.isSaveToConfig()) {
            return;
        }

        String key = setting.getNameKey();

        if (setting instanceof BooleanSetting) {
            moduleData.addProperty(key, ((BooleanSetting) setting).isValue());
        } else if (setting instanceof ValueSetting) {
            moduleData.addProperty(key, ((ValueSetting) setting).getValue());
        } else if (setting instanceof TextSetting) {
            String value = ((TextSetting) setting).getText();
            value = value.replace(" ", "%%").replace("/", "++");
            moduleData.addProperty(key, value);
        } else if (setting instanceof BindSetting) {
            moduleData.addProperty(key, ((BindSetting) setting).getKey());
        } else if (setting instanceof ColorSetting) {
            moduleData.addProperty(key, ((ColorSetting) setting).getColor());
        } else if (setting instanceof SelectSetting) {
            moduleData.addProperty(key, ((SelectSetting) setting).getSelected());
        } else if (setting instanceof MultiSelectSetting) {
            List<String> selected = ((MultiSelectSetting) setting).getSelected();
            moduleData.addProperty(key, String.join(",", selected));
        } else if (setting instanceof MultiColorSetting) {
            MultiColorSetting multiColor = (MultiColorSetting) setting;
            JsonObject colorObject = new JsonObject();

            colorObject.addProperty("selectedColorIndex", multiColor.getSelectedColorIndex());

            JsonArray colorsArray = new JsonArray();
            for (ColorSetting color : multiColor.getAllColors()) {
                colorsArray.add(color.getColor());
            }
            colorObject.add("colors", colorsArray);

            moduleData.add(key, colorObject);
        } else if (setting instanceof GroupSetting) {
            GroupSetting group = (GroupSetting) setting;
            JsonObject groupObject = new JsonObject();

            groupObject.addProperty("state", group.isValue());

            for (Setting subSetting : group.getSubSettings()) {
                saveSetting(subSetting, groupObject);
            }

            moduleData.add(key, groupObject);
        }
    }

    public void delete(@NotNull File file) {
        file.delete();
    }

    public void delete(String name) {
        File file = new File(CONFIGS_FOLDER, name + ".soup");
        if (!file.exists()) {
            return;
        }
        delete(file);
    }

    public List<String> getConfigList() {
        if (!MAIN_FOLDER.exists() || MAIN_FOLDER.listFiles() == null) {
            return new ArrayList<>();
        }

        List<String> list = new ArrayList<>();

        if (CONFIGS_FOLDER.listFiles() != null) {
            for (File file : Arrays.stream(Objects.requireNonNull(CONFIGS_FOLDER.listFiles()))
                    .filter(f -> f.getName().endsWith(".soup"))
                    .toList()) {
                list.add(file.getName().replace(".soup", ""));
            }
        }
        return list;
    }

    public void saveCurrentConfig() {
        if (currentConfig == null) {
            return;
        }

        if (!FILES_FOLDER.exists()) {
            FILES_FOLDER.mkdirs();
        }

        File file = new File(FILES_FOLDER, "currentCfg");
        try {
            if (!file.exists()) {
                file.createNewFile();
            }

            try (FileWriter writer = new FileWriter(file)) {
                writer.write(currentConfig.getName().replace(".soup", ""));
            }
        } catch (Exception e) {
            LoggerUtil.error("Failed to save current config name", e);
        }
    }

    public File loadCurrentConfig() {
        if (!FILES_FOLDER.exists()) {
            FILES_FOLDER.mkdirs();
        }

        File file = new File(FILES_FOLDER, "currentCfg");
        String name = "default";

        try {
            if (file.exists()) {
                try (Scanner reader = new Scanner(file)) {
                    while (reader.hasNextLine()) {
                        name = reader.nextLine();
                    }
                }
            }
        } catch (Exception e) {
            LoggerUtil.error("Failed to load current config name", e);
        }

        currentConfig = new File(CONFIGS_FOLDER, name + ".soup");
        return currentConfig;
    }

    private void onUnload() {
        for (Module module : moduleRepository.modules()) {
            if (module.isEnabled()) {
                module.setStateSilent(false);
            }
        }
    }

    private void onLoad() {
        for (Module module : moduleRepository.modules()) {
            if (module.isEnabled()) {
                module.setStateSilent(true);
            }
        }

        KeyBind.reloadGlobalSettings();
    }

    public void createDefaultConfig() {
        File defaultConfig = new File(CONFIGS_FOLDER, "default.soup");
        if (!defaultConfig.exists()) {
            save(defaultConfig);
            currentConfig = defaultConfig;
            saveCurrentConfig();
            LoggerUtil.info("Created default config");
        }
    }

    public void initialize() {
        createDefaultConfig();
        File config = loadCurrentConfig();
        isLoadingConfig = true;
        try {
            if (config.exists()) {
                load(config);
            } else {
                createDefaultConfig();
            }
        } finally {
            isLoadingConfig = false;
        }
    }

    public void shutdown() {
        try {
            if (lastChangeTime > 0) {
                saveCurrentActiveConfig();
                lastChangeTime = 0;
            }

            autoSaveScheduler.shutdown();
            if (!autoSaveScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                autoSaveScheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            autoSaveScheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

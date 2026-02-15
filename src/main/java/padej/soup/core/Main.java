package padej.soup.core;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventManager;
import padej.soup.api.feature.draggable.DraggableRepository;
import padej.soup.api.feature.module.ModuleProvider;
import padej.soup.api.feature.module.ModuleRepository;
import padej.soup.api.feature.module.ModuleSwitcher;
import padej.soup.api.file.DirectoryCreator;
import padej.soup.api.file.FileController;
import padej.soup.api.file.FileRepository;
import padej.soup.api.file.exception.FileProcessingException;
import padej.soup.api.repository.box.BoxRepository;
import padej.soup.api.repository.config.ConfigManager;
import padej.soup.api.repository.config.ConfigUtils;
import padej.soup.api.system.activity.ActivityManager;
import padej.soup.api.system.discord.DiscordManager;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.compat.ModCompatibility;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.other.RoleCache;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.core.client.ClientInfo;
import padej.soup.core.client.ClientInfoProvider;
import padej.soup.core.listener.ListenerRepository;
import padej.soup.core.server.ServerApi;
import padej.soup.core.server.ServerLimitCfg;
import padej.soup.implement.features.modules.other.EndCrystal;
import padej.soup.implement.menu.MenuScreen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.File;

@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Main implements ModInitializer {

    @Getter
    static Main instance;
    EventManager eventManager = new EventManager();
    ModuleRepository moduleRepository;
    ModuleSwitcher moduleSwitcher;
    ModuleProvider moduleProvider;
    DraggableRepository draggableRepository;
    BoxRepository boxRepository;
    DiscordManager discordManager;
    ActivityManager activityManager;
    FileRepository fileRepository;
    FileController fileController;
    ScissorManager scissorManager = new ScissorManager();
    ClientInfoProvider clientInfoProvider;
    ListenerRepository listenerRepository;
    ConfigManager configManager;
    ServerApi serverApi;
    boolean initialized;

    @Override
    public void onInitialize() {
        instance = this;

        ModCompatibility.printCompatibilityInfo();

        initLocalization();
        initClientInfoProvider();
        initModules();
        initDraggable();
        initBox();
        initConfigManager();
        initFileManager();
        initListeners();
        initDiscordRPC();
        initActivityManager();
        initServerApi();
        initResourcePack();
        SoundManager.init();
        MenuScreen menuScreen = new MenuScreen();
        menuScreen.initialize();

        initialized = true;

        WorldRenderEvents.AFTER_ENTITIES.register(EndCrystal.getInstance()::drawCrystals);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (configManager != null) {
                LoggerUtil.info("Shutting down ConfigManager...");
                configManager.shutdown();
            }
            if (activityManager != null) {
                LoggerUtil.info("Saving activity data...");
                activityManager.saveToFile();
            }
            if (serverApi != null) {
                LoggerUtil.info("Stopping ServerApi...");
                serverApi.stop();
            }
            LoggerUtil.info("Shutting down RoleCache reconnection scheduler...");
            RoleCache.shutdown();
        }, "SoupAPI-Shutdown"));

    }

    private void drawDebugOnHud(DrawContext context, RenderTickCounter tickCounter) {
        String text = String.format("HP: %s | ItemProg: %s | ItemsOv: %s",
            ServerLimitCfg.showHp(),
            ServerLimitCfg.showItemUsingProgress(),
            ServerLimitCfg.showItemsOverlay()
        );
        context.drawText(MinecraftClient.getInstance().textRenderer, text, 5, 50, 0xFF_FFFFFF, true);

        String text2 = String.format("Items: %s | Friends: %s | Elytra: %s",
            ServerLimitCfg.showItems(),
            ServerLimitCfg.showFriendsTargetRender(),
            ServerLimitCfg.showElytraTrail()
        );
        context.drawText(MinecraftClient.getInstance().textRenderer, text2, 5, 60, 0xFF_FFFFFF, true);
    }

    private void initLocalization() {
        LocalizationManager.getInstance();
    }

    private void initDraggable() {
        draggableRepository = new DraggableRepository();
        draggableRepository.setup();
    }

    private void initBox() {
        boxRepository = new BoxRepository(eventManager);
    }

    private void initModules() {
        moduleRepository = new ModuleRepository();
        moduleRepository.setup();
        moduleProvider = new ModuleProvider(moduleRepository.modules());
        moduleSwitcher = new ModuleSwitcher(moduleRepository.modules(), eventManager);
    }

    private void initDiscordRPC() {
        discordManager = new DiscordManager();
        discordManager.init();
    }

    private void initServerApi() {
        serverApi = new ServerApi();
        serverApi.start();
        LoggerUtil.info("ServerApi initialized");
    }

    private void initClientInfoProvider() {
        File clientDirectory = new File(MinecraftClient.getInstance().runDirectory, "\\soupapi\\");
        File filesDirectory = new File(clientDirectory, "\\files\\");
        File moduleFilesDirectory = new File(filesDirectory, "\\config\\");
        clientInfoProvider = new ClientInfo(clientDirectory, filesDirectory, moduleFilesDirectory);
    }

    private void initConfigManager() {
        configManager = new ConfigManager(moduleRepository);
        configManager.setDraggableRepository(draggableRepository);
        ConfigUtils.initializeConfigManager(configManager);
    }

    private void initFileManager() {
        DirectoryCreator directoryCreator = new DirectoryCreator();
        directoryCreator.createDirectories(clientInfoProvider.clientDir(), clientInfoProvider.filesDir());
        fileRepository = new FileRepository();
        fileRepository.setup(this);
        fileController = new FileController(fileRepository.getClientFiles(), clientInfoProvider.filesDir(), clientInfoProvider.configsDir());
        try {
            fileController.loadFiles();
            fileController.startAutoSave();
        } catch (FileProcessingException e) {
            LoggerUtil.error("Error occurred while loading files: " + e.getMessage() + " " + e.getCause());
        }
    }


    private void initListeners() {
        listenerRepository = new ListenerRepository();
        listenerRepository.setup();
    }

    private void initActivityManager() {
        activityManager = new ActivityManager();
        activityManager.loadFromFile();

        activityManager.startSession();
    }

    private void initResourcePack() {
        ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.of("soupapi", "soup_icons"),
                FabricLoader.getInstance()
                        .getModContainer("soupapi")
                        .orElseThrow(),
                Text.literal("Soup API Icons"),
                ResourcePackActivationType.ALWAYS_ENABLED
        );

        LoggerUtil.info("Obfuscated texture system initialized");
    }
}

package padej.soup.core.server;

import java.util.HashMap;
import java.util.Map;

/**
 * Server configuration management removed.
 * This client does not contain server communication code.
 */
public class ServerConfigManager {

    public static String getCurrentServerAddress() {
        return null;
    }

    public static boolean isOnManagedServer() {
        return false;
    }

    public static boolean getConfigValue(String key, boolean defaultValue) {
        return defaultValue;
    }

    public static void refresh() {
        // Server config refresh removed
    }

    public static void refreshAll() {
        // Server config refresh removed
    }

    public static String getCurrentServerDisplayName() {
        return "Unknown";
    }

    public static Map<String, String> getRegisteredServers() {
        return new HashMap<>();
    }

    public static boolean getVisibilitySetting(String visibilityLevel, String property, boolean defaultValue) {
        return defaultValue;
    }

    public static boolean canBeTargeted(String visibilityLevel) {
        return true;
    }

    public static boolean showSkin(String visibilityLevel) {
        return true;
    }

    public static boolean showName(String visibilityLevel) {
        return true;
    }

    public static boolean showChinaHat(String visibilityLevel) {
        return true;
    }

    public static boolean showTrails(String visibilityLevel) {
        return true;
    }

    public static boolean showHp(String visibilityLevel) {
        return true;
    }

    public static void onServerJoin(String serverAddress) {
        // Server join handling removed
    }

    public static boolean isInitialLoadSuccessful() {
        return false;
    }

    public static boolean needsForceFetch() {
        return false;
    }
}

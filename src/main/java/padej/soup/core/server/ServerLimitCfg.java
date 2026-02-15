package padej.soup.core.server;

import net.minecraft.entity.LivingEntity;

/**
 * Server limit configuration removed.
 * All features are enabled by default in this client.
 */
public class ServerLimitCfg {

    public static boolean showHp() {
        return true;
    }

    public static boolean showHp(LivingEntity entity) {
        return true;
    }

    public static boolean showItemUsingProgress() {
        return true;
    }

    public static boolean showItemsOverlay() {
        return true;
    }

    public static boolean showItems() {
        return true;
    }

    public static boolean showFriendsTargetRender() {
        return true;
    }

    public static boolean showElytraTrail() {
        return true;
    }

    public static void refresh() {
        // Server config refresh removed
    }

    public static void refreshAll() {
        // Server config refresh removed
    }

    public static boolean isOnManagedServer() {
        return false;
    }

    public static String getCurrentServerName() {
        return "Unknown";
    }
}

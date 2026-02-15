package padej.soup.api.system.discord;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.system.discord.utils.DiscordEventHandlers;
import padej.soup.api.system.discord.utils.DiscordRPC;
import padej.soup.api.system.discord.utils.DiscordRichPresence;
import padej.soup.api.system.discord.utils.RPCButton;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.other.BufferUtil;
import padej.soup.core.Main;
import padej.soup.implement.features.modules.mctiers.Balancer;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.time.LocalDate;
import java.time.Month;

@Setter
@Getter
public class DiscordManager {
    private final DiscordDaemonThread discordDaemonThread = new DiscordDaemonThread();
    private boolean running = true;
    private DiscordInfo info = new DiscordInfo("Unknown", "", "");
    private Identifier avatarId;
    private long startTimestamp = System.currentTimeMillis() / 1000;

    public void init() {
        String osName = System.getProperty("os.name").toLowerCase();
        if (!osName.contains("win")) {
            LoggerUtil.info("Discord RPC is disabled on non-Windows systems (detected OS: " + osName + ")");
            this.running = false;
            return;
        }

        DiscordEventHandlers handlers = new DiscordEventHandlers.Builder().ready((user) -> {
            Main.getInstance().getDiscordManager().setInfo(
                    new DiscordInfo(
                            user.username,
                            "https://cdn.discordapp.com/avatars/" + user.userId + "/" + user.avatar + ".png",
                            user.userId
                    )
            );

            updatePresence();
        }).build();

        DiscordRPC.INSTANCE.Discord_Initialize("1363751101794619463", handlers, true, "");
        discordDaemonThread.start();
    }

    public void stopRPC() {
        DiscordRPC.INSTANCE.Discord_Shutdown();
        this.running = false;
    }

    public void load() throws IOException {
        if (avatarId == null && !info.avatarUrl.isEmpty()) {
            avatarId = BufferUtil.registerDynamicTexture("avatar-", BufferUtil.getHeadFromURL(info.avatarUrl));
        }
    }

    private void updatePresence() {
        Month month = LocalDate.now().getMonth();
        String imageUrl = month == Month.DECEMBER || month == Month.JANUARY || month == Month.FEBRUARY ?
                "https://i.postimg.cc/gJdDrs0D/soup-winter.gif" : "https://i.postimg.cc/4dSdyVcw/lv-0-20251005210442.gif";

        DiscordRichPresence.Builder builder = new DiscordRichPresence.Builder()
                .setStartTimestamp(startTimestamp)
                .setLargeImage(imageUrl, "Soup Visuals")
                .setButtons(
                        RPCButton.create("Download", "https://modrinth.com/mod/soup-api"),
                        RPCButton.create("Discord Server", "https://discord.gg/gT35BwzMET")
                );

        if (Balancer.getInstance().isEnabled()) {
            String smallIcon = Balancer.getInstance().rpcIcon();
            if (!smallIcon.isEmpty()) {
                builder.setSmallImage(smallIcon, Balancer.getInstance().fixType.getSelected());
            }
        }

        DiscordRPC.INSTANCE.Discord_UpdatePresence(builder.build());
    }

    private class DiscordDaemonThread extends Thread {
        @Override
        public void run() {
            this.setName("Discord-RPC");

            try {
                while (Main.getInstance().getDiscordManager().isRunning()) {
                    DiscordRPC.INSTANCE.Discord_RunCallbacks();
                    load();
                    updatePresence();
                    Thread.sleep(15000);
                }
            } catch (Exception exception) {
                LoggerUtil.error("Stop Discord RPC " + exception.getMessage());
                stopRPC();
            }
            super.run();
        }
    }

    public record DiscordInfo(String userName, String avatarUrl, String userId) {
    }
}
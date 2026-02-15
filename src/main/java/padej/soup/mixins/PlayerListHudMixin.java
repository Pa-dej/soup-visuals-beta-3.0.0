package padej.soup.mixins;

import com.mojang.authlib.GameProfile;
import padej.soup.api.repository.client.ClientUserRepository;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.base.util.render.BadgeRenderer;
import padej.soup.implement.features.modules.hud.TabList;
import padej.soup.mixins.accessor.PlayerListEntryAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(value = PlayerListHud.class, priority = 10000)
public abstract class PlayerListHudMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    public abstract Text getPlayerName(PlayerListEntry entry);

    @Unique
    private static final int ICON_WIDTH = 12;

    @Unique
    private final Map<String, PlayerListEntry> soupapi$entryByText = new HashMap<>();

    @Unique
    private final Map<String, int[]> soupapi$friendBackgrounds = new HashMap<>();

    @Redirect(
            method = "render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/scoreboard/Scoreboard;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/PlayerListHud;getPlayerName(Lnet/minecraft/client/network/PlayerListEntry;)Lnet/minecraft/text/Text;"
            )
    )
    private Text capturePlayerEntry(PlayerListHud instance, PlayerListEntry entry) {
        Text playerName = this.getPlayerName(entry);
        if (playerName != null) {
            soupapi$entryByText.put(playerName.getString(), entry);
        }
        return playerName;
    }

    @Redirect(
            method = "render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/scoreboard/Scoreboard;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V",
                    ordinal = 2
            )
    )
    private void captureFillCoordinates(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        context.fill(x1, y1, x2, y2, color);

        int[] coords = new int[]{x1, y1, x2, y2};
        soupapi$friendBackgrounds.put("y_" + y1, coords);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/scoreboard/Scoreboard;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At("HEAD")
    )
    private void clearFriendBackgrounds(CallbackInfo ci) {
        soupapi$friendBackgrounds.clear();
    }

    @Redirect(
            method = "render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/scoreboard/Scoreboard;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;" +
                            "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;" +
                            "Lnet/minecraft/text/Text;III)I"
            )
    )
    private int redirectDrawText(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
        String textString = text.getString();

        PlayerListEntry entry = soupapi$entryByText.get(textString);

        if (entry != null) {
            GameProfile profile = ((PlayerListEntryAccessor) entry).getProfile();
            String realUsername = profile.getName();

            TabList tabList = TabList.getInstance();
            if (tabList != null && tabList.isEnabled() && FriendUtils.isFriend(realUsername)) {
                int[] coords = soupapi$friendBackgrounds.get("y_" + y);
                if (coords != null) {
                    int friendBgColor = tabList.getFriendBackgroundColor();
                    context.fill(coords[0], coords[1], coords[2], coords[3], friendBgColor);
                }
            }

            if (ClientUserRepository.containsUser(realUsername)) {
                BadgeRenderer.render2D(context.getMatrices(), context.vertexConsumers, x, y, realUsername);
                return context.drawTextWithShadow(textRenderer, text, x + ICON_WIDTH, y, color);
            }
        }

        return context.drawTextWithShadow(textRenderer, text, x, y, color);
    }
}

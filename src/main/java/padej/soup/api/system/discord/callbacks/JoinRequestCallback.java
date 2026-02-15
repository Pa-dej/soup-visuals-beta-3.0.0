package padej.soup.api.system.discord.callbacks;

import com.sun.jna.Callback;
import padej.soup.api.system.discord.utils.DiscordUser;

public interface JoinRequestCallback extends Callback {
    void apply(DiscordUser var1);
}
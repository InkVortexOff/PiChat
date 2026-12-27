package pi6.f1xal.ru;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JoinQuitListener implements Listener {

    private final PiChat plugin;

    public JoinQuitListener(PiChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        boolean first = plugin.storage().registerJoin(player);

        String path = first ? "messages.first-join" : "messages.join";

        String message = plugin.getConfig().getString(path, "{prefix}&a{player} Присоединился");
        event.setJoinMessage(format(player, message));

        if (plugin.discord() != null && plugin.getConfig().getBoolean("discord.send-join-quit", true)) {
            String channelId = plugin.resolveDiscordChannel("discord.join-quit-channel-id");
            plugin.discord().send(channelId, player.getName() + " присоединился" + (first ? " (впервые)" : ""));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        String message = plugin.getConfig().getString("messages.quit", "{prefix}&c{player} вышел");
        event.setQuitMessage(format(player, message));

        if (plugin.discord() != null && plugin.getConfig().getBoolean("discord.send-join-quit", true)) {
            String channelId = plugin.resolveDiscordChannel("discord.join-quit-channel-id");
            plugin.discord().send(channelId, player.getName() + " вышел");
        }
    }

    private String format(Player player, String message) {
        String prefix = plugin.getPrefix(player);

        return Util.color(
                message.replace("{prefix}", prefix)
                        .replace("{player}", player.getName())
        );
    }
}
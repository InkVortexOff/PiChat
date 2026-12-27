package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ChatManager {

    private final PiChat plugin;

    public ChatManager(PiChat plugin) {
        this.plugin = plugin;
    }

    public void sendLocal(Player sender, String message) {
        if (plugin.chatLog() != null) {
            plugin.chatLog().local(sender.getName(), message);
        }

        int radius = plugin.getConfig().getInt("settings.local-radius", 100);
        int radiusSquared = radius * radius;

        Location location = sender.getLocation();

        String format = plugin.getConfig().getString(
                "messages.local-format",
                "{prefix}&7[Л] &r{player}: &f{message}"
        );

        String formatted = formatMessage(sender, message, format);

        boolean senderReceived = false;

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (location.getWorld() == null || online.getWorld() == null) {
                continue;
            }

            if (!online.getWorld().equals(location.getWorld())) {
                continue;
            }

            try {
                if (online.getLocation().distanceSquared(location) <= radiusSquared) {
                    online.sendMessage(formatted);

                    if (online.getUniqueId().equals(sender.getUniqueId())) {
                        senderReceived = true;
                    }
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (!senderReceived) {
            sender.sendMessage(formatted);
        }

        String spyFormat = plugin.getConfig().getString(
                "messages.spy-format",
                "{prefix}&8[SPY] &7[Л] &r{player}: &f{message}"
        );

        String spyFormatted = formatMessage(sender, message, spyFormat);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(sender.getUniqueId())) {
                continue;
            }

            if (!online.hasPermission("pichat.spy")) {
                continue;
            }

            if (!plugin.storage().isSpy(online.getUniqueId())) {
                continue;
            }

            boolean inRadius = false;

            if (location.getWorld() != null
                    && online.getWorld() != null
                    && online.getWorld().equals(location.getWorld())) {
                try {
                    inRadius = online.getLocation().distanceSquared(location) <= radiusSquared;
                } catch (IllegalArgumentException ignored) {
                }
            }

            if (!inRadius) {
                online.sendMessage(spyFormatted);
            }
        }

        if (plugin.discord() != null && plugin.getConfig().getBoolean("discord.send-local", false)) {
            String channelId = plugin.resolveDiscordChannel("discord.local-channel-id");
            plugin.discord().send(channelId, "[L] " + sender.getName() + ": " + message);
        }
    }

    public void sendGlobal(CommandSender sender, String message) {
        if (plugin.chatLog() != null) {
            plugin.chatLog().global(sender.getName(), message);
        }

        String format = plugin.getConfig().getString(
                "messages.global-format",
                "{prefix}&6[Г] &r{player}: &f{message}"
        );

        String formatted = formatMessage(sender, message, format);

        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendMessage(formatted);
        }

        Bukkit.getConsoleSender().sendMessage(formatted);

        if (plugin.discord() != null && plugin.getConfig().getBoolean("discord.send-global", true)) {
            String channelId = plugin.resolveDiscordChannel("discord.global-channel-id");
            plugin.discord().send(channelId, "[G] " + sender.getName() + ": " + message);
        }
    }

    private String formatMessage(CommandSender sender, String message, String format) {
        String prefix = "";

        if (sender instanceof Player player) {
            prefix = plugin.getPrefix(player);
        }

        return Util.color(
                format.replace("{prefix}", prefix)
                        .replace("{player}", sender.getName())
                        .replace("{message}", message)
        );
    }
}
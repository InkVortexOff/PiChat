package pi6.f1xal.ru;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ChatListener implements Listener {

    private final PiChat plugin;

    private final boolean censorshipEnabled;
    private final boolean replaceWithAsterisks;
    private final Set<String> badWords = new HashSet<>();
    private final Set<String> exceptions = new HashSet<>();
    private final String blockMessage;
    private final String bypassPermission;

    public ChatListener(PiChat plugin) {
        this.plugin = plugin;
        this.censorshipEnabled = plugin.getConfig().getBoolean("censorship.enabled", true);
        this.replaceWithAsterisks = plugin.getConfig().getBoolean("censorship.replace-with-asterisks", false);
        this.blockMessage = plugin.getConfig().getString("censorship.block-message", "&cПожалуйста, не ругайтесь в чате.");
        this.bypassPermission = plugin.getConfig().getString("censorship.bypass-permission", "pichat.bypass");

        for (String word : plugin.getConfig().getStringList("censorship.words")) {
            if (word != null && !word.isBlank()) {
                badWords.add(normalize(word));
            }
        }
        for (String word : plugin.getConfig().getStringList("censorship.exceptions")) {
            if (word != null && !word.isBlank()) {
                exceptions.add(normalize(word));
            }
        }
    }

    private static String normalize(String word) {
        return word.toLowerCase(Locale.ROOT)
                .replace("ё", "е")
                .replaceAll("[^a-zа-я0-9]", "");
    }

                                                                             
    private String findBadWord(String message) {
        String normalized = normalize(message);
        for (String bad : badWords) {
            
            boolean inException = false;
            for (String ex : exceptions) {
                if (normalized.contains(ex)) {
                    inException = true;
                    break;
                }
            }
            if (inException) {
                continue;
            }
            if (normalized.contains(bad)) {
                return bad;
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return;
        }

        
        if (censorshipEnabled && !player.hasPermission(bypassPermission)) {
            String bad = findBadWord(message);
            if (bad != null) {
                if (replaceWithAsterisks) {
                    message = message.replaceAll("(?i)(?<![a-zа-я0-9])" + bad + "(?![a-zа-я0-9])", "***");
                    event.setMessage(message);
                } else {
                    player.sendMessage(Util.color(blockMessage));
                    event.setCancelled(true);
                    plugin.getLogger().info("Брань заблокирована у " + player.getName());
                    return;
                }
            }
        }

        String blockReason = plugin.storage().getPublicChatBlockReason(player);

        if (blockReason != null) {
            player.sendMessage(blockReason);
            event.setCancelled(true);
            plugin.getLogger().info("Blocked chat from " + player.getName() + ": " + blockReason);
            return;
        }

        event.setCancelled(true);

        String globalPrefix = plugin.getConfig().getString("settings.global-prefix", "!");

        boolean global = false;

        if (globalPrefix != null && !globalPrefix.isEmpty() && message.startsWith(globalPrefix)) {
            global = true;
            message = message.substring(globalPrefix.length()).trim();
        }

        if (message.isEmpty()) {
            return;
        }

        if (global) {
            if (player.hasPermission("pichat.global") || player.hasPermission("pichat.*")) {
                plugin.chat().sendGlobal(player, message);
            } else {
                player.sendMessage(Util.color(
                        plugin.getConfig().getString("messages.no-permission", "&cНедостаточно прав.")
                ));
            }
        } else {
            plugin.chat().sendLocal(player, message);
        }
    }
}
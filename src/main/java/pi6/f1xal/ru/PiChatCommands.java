package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class PiChatCommands implements TabExecutor {

    private final PiChat plugin;

    public PiChatCommands(PiChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "pm":
                return pm(sender, args);
            case "global":
                return global(sender, args);
            case "ignore":
                return ignore(sender, args);
            case "spy":
                return spy(sender, args);
            case "mute":
                return mute(sender, args, false);
            case "tempmute":
                return mute(sender, args, true);
            case "unmute":
                return unmute(sender, args);
            case "muteip":
                return muteIp(sender, args, false);
            case "tempmuteip":
                return muteIp(sender, args, true);
            case "unmuteip":
                return unmuteIp(sender, args);
            case "chatlog":
                return chatLog(sender, args);
            default:
                return false;
        }
    }

    private boolean pm(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            return playerOnly(sender);
        }

        Player player = (Player) sender;

        if (!player.hasPermission("pichat.pm")) {
            return noPermission(player);
        }

        if (args.length < 2) {
            player.sendMessage(Util.color("&cИспользование: /pm <игрок> <сообщение>"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);

        if (target == null) {
            player.sendMessage(Util.color("&cИгрок не онлайн."));
            return true;
        }

        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(Util.color("&cНельзя писать самому себе."));
            return true;
        }

        String blockReason = plugin.storage().getPrivateMessageBlockReason(player);

        if (blockReason != null) {
            player.sendMessage(blockReason);
            plugin.getLogger().info("Blocked PM from " + player.getName() + " to " + target.getName() + ": " + blockReason);
            return true;
        }

        if (plugin.storage().isIgnoring(target.getUniqueId(), player.getUniqueId())) {
            player.sendMessage(Util.color("&cЭтот игрок вас игнорирует."));
            return true;
        }

        if (plugin.storage().isIgnoring(player.getUniqueId(), target.getUniqueId())) {
            player.sendMessage(Util.color("&cВы игнорируете этого игрока."));
            return true;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

        if (message.trim().isEmpty()) {
            player.sendMessage(Util.color("&cСообщение пустое."));
            return true;
        }

        player.sendMessage(Util.color("&d[Я -> " + target.getName() + "] &f" + message));
        target.sendMessage(Util.color("&d[" + player.getName() + " -> я] &f" + message));

        if (plugin.chatLog() != null) {
            plugin.chatLog().whisper(player.getName(), target.getName(), message);
        }

        
        sendWhisperToDiscord(player.getName(), target.getName(), message);

        return true;
    }

    private void sendWhisperToDiscord(String from, String to, String message) {
        if (plugin.discord() == null) {
            return;
        }

        if (!plugin.getConfig().getBoolean("discord.send-whispers", false)) {
            return;
        }

        String channelId = plugin.resolveDiscordChannel("discord.whisper-channel-id");
        String discordMessage = "[" + from + " -> " + to + "] " + message;

        plugin.discord().send(channelId, discordMessage);
    }

    private boolean global(CommandSender sender, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;

            if (!player.hasPermission("pichat.global")) {
                return noPermission(player);
            }

            String blockReason = plugin.storage().getPublicChatBlockReason(player);

            if (blockReason != null) {
                player.sendMessage(blockReason);
                return true;
            }
        }

        if (args.length == 0) {
            sender.sendMessage(Util.color("&cИспользование: /global <сообщение>"));
            return true;
        }

        String message = String.join(" ", args);
        plugin.chat().sendGlobal(sender, message);

        return true;
    }

    private boolean ignore(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            return playerOnly(sender);
        }

        Player player = (Player) sender;

        if (!player.hasPermission("pichat.ignore")) {
            return noPermission(player);
        }

        if (args.length != 1) {
            player.sendMessage(Util.color("&cИспользование: /ignore <игрок>"));
            return true;
        }

        OfflinePlayer target = findOfflinePlayer(args[0]);

        if (target == null || target.getUniqueId() == null) {
            player.sendMessage(Util.color("&cИгрок не найден."));
            return true;
        }

        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(Util.color("&cНельзя игнорировать самого себя."));
            return true;
        }

        boolean nowIgnoring = plugin.storage().toggleIgnore(player.getUniqueId(), target.getUniqueId());

        String name = target.getName() != null ? target.getName() : args[0];

        if (nowIgnoring) {
            player.sendMessage(Util.color("&cВы игнорируете игрока " + name + "."));
        } else {
            player.sendMessage(Util.color("&aВы перестали игнорировать игрока " + name + "."));
        }

        return true;
    }

    private boolean spy(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            return playerOnly(sender);
        }

        Player player = (Player) sender;

        if (!player.hasPermission("pichat.spy")) {
            return noPermission(player);
        }

        boolean value;

        if (args.length == 0) {
            value = plugin.storage().toggleSpy(player.getUniqueId());
        } else if (args[0].equalsIgnoreCase("on")) {
            value = plugin.storage().setSpy(player.getUniqueId(), true);
        } else if (args[0].equalsIgnoreCase("off")) {
            value = plugin.storage().setSpy(player.getUniqueId(), false);
        } else {
            player.sendMessage(Util.color("&cИспользование: /spy <on|off>"));
            return true;
        }

        if (value) {
            player.sendMessage(Util.color("&aСлежка за локальным чатом включена."));
        } else {
            player.sendMessage(Util.color("&cСлежка за локальным чатом выключена."));
        }

        return true;
    }

    private boolean mute(CommandSender sender, String[] args, boolean temp) {
        String permission = temp ? "pichat.tempmute" : "pichat.mute";

        if (!sender.hasPermission(permission) && !sender.hasPermission("pichat.*")) {
            return noPermission(sender);
        }

        int minArgs = temp ? 2 : 1;

        if (args.length < minArgs) {
            if (temp) {
                sender.sendMessage(Util.color("&cИспользование: /tempmute <игрок> <время> [причина]"));
            } else {
                sender.sendMessage(Util.color("&cИспользование: /mute <игрок> [причина]"));
            }
            return true;
        }

        OfflinePlayer target = findOfflinePlayer(args[0]);

        if (target == null || target.getUniqueId() == null) {
            sender.sendMessage(Util.color("&cИгрок не найден."));
            return true;
        }

        long expires = 0;
        int reasonStart = 1;

        if (temp) {
            try {
                expires = System.currentTimeMillis() + Util.parseDuration(args[1]);
            } catch (IllegalArgumentException e) {
                sender.sendMessage(Util.color("&cНеверная длительность. Примеры: 10s, 5m, 1h, 1d."));
                return true;
            }

            reasonStart = 2;
        }

        String reason = "Не указана";

        if (args.length > reasonStart) {
            reason = String.join(" ", Arrays.copyOfRange(args, reasonStart, args.length));
        }

        plugin.storage().setMuted(target.getUniqueId(), expires, reason);

        String name = target.getName() != null ? target.getName() : args[0];
        String time = temp ? Util.formatMillis(expires - System.currentTimeMillis()) : "навсегда";

        sender.sendMessage(Util.color(
                "&aИгрок " + name + " заглушен " + (temp ? "на " + time : "навсегда") +
                        ". Причина: " + reason
        ));

        Player onlineTarget = Bukkit.getPlayer(target.getUniqueId());

        if (onlineTarget != null) {
            onlineTarget.sendMessage(Util.color(
                    "&cВы были заглушены. Причина: " + reason +
                            (temp ? ". Осталось: " + time : ". Навсегда")
            ));
        }

        return true;
    }

    private boolean unmute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pichat.unmute") && !sender.hasPermission("pichat.*")) {
            return noPermission(sender);
        }

        if (args.length != 1) {
            sender.sendMessage(Util.color("&cИспользование: /unmute <игрок>"));
            return true;
        }

        OfflinePlayer target = findOfflinePlayer(args[0]);

        if (target == null || target.getUniqueId() == null) {
            sender.sendMessage(Util.color("&cИгрок не найден."));
            return true;
        }

        plugin.storage().unmute(target.getUniqueId());

        String name = target.getName() != null ? target.getName() : args[0];

        sender.sendMessage(Util.color("&aИгрок " + name + " разглушен."));

        Player onlineTarget = Bukkit.getPlayer(target.getUniqueId());

        if (onlineTarget != null) {
            onlineTarget.sendMessage(Util.color("&aВы были разглушены."));
        }

        return true;
    }

    private boolean muteIp(CommandSender sender, String[] args, boolean temp) {
        String permission = temp ? "pichat.tempmuteip" : "pichat.muteip";

        if (!sender.hasPermission(permission) && !sender.hasPermission("pichat.*")) {
            return noPermission(sender);
        }

        int minArgs = temp ? 2 : 1;

        if (args.length < minArgs) {
            if (temp) {
                sender.sendMessage(Util.color("&cИспользование: /tempmuteip <игрок|IP> <время> [причина]"));
            } else {
                sender.sendMessage(Util.color("&cИспользование: /muteip <игрок|IP> [причина]"));
            }
            return true;
        }

        String ip = resolveIp(args[0]);

        if (ip == null) {
            sender.sendMessage(Util.color("&cНе удалось определить IP. Укажите IP или игрока."));
            return true;
        }

        long expires = 0;
        int reasonStart = 1;

        if (temp) {
            try {
                expires = System.currentTimeMillis() + Util.parseDuration(args[1]);
            } catch (IllegalArgumentException e) {
                sender.sendMessage(Util.color("&cНеверная длительность. Примеры: 10s, 5m, 1h, 1d."));
                return true;
            }

            reasonStart = 2;
        }

        String reason = "Не указана";

        if (args.length > reasonStart) {
            reason = String.join(" ", Arrays.copyOfRange(args, reasonStart, args.length));
        }

        plugin.storage().muteIp(ip, expires, reason);

        String time = temp ? Util.formatMillis(expires - System.currentTimeMillis()) : "навсегда";

        sender.sendMessage(Util.color(
                "&aIP " + ip + " заглушен " + (temp ? "на " + time : "навсегда") +
                        ". Причина: " + reason
        ));

        return true;
    }

    private boolean unmuteIp(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pichat.unmuteip") && !sender.hasPermission("pichat.*")) {
            return noPermission(sender);
        }

        if (args.length != 1) {
            sender.sendMessage(Util.color("&cИспользование: /unmuteip <игрок|IP>"));
            return true;
        }

        String ip = resolveIp(args[0]);

        if (ip == null) {
            sender.sendMessage(Util.color("&cНе удалось определить IP. Укажите IP или игрока."));
            return true;
        }

        plugin.storage().unmuteIp(ip);

        sender.sendMessage(Util.color("&aIP " + ip + " разглушен."));

        return true;
    }

                                                                         
    private boolean chatLog(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pichat.chatlog") && !sender.hasPermission("pichat.*")) {
            return noPermission(sender);
        }

        if (args.length < 1) {
            sender.sendMessage(Util.color(plugin.getConfig().getString(
                    "messages.chatlog-usage",
                    "&cИспользование: /chatlog <игрок> [количество]")));
            return true;
        }

        int limit = 20;

        if (args.length >= 2) {
            try {
                limit = Integer.parseInt(args[1]);
            } catch (NumberFormatException exception) {
                limit = -1;
            }

            if (limit <= 0) {
                sender.sendMessage(Util.color(plugin.getConfig().getString(
                        "messages.chatlog-usage",
                        "&cИспользование: /chatlog <игрок> [количество]")));
                return true;
            }

            limit = Math.min(limit, 100);
        }

        String name = args[0];
        List<ChatLog.Entry> entries = plugin.chatLog().recentFor(name, limit);

        if (entries.isEmpty()) {
            sender.sendMessage(Util.color(plugin.getConfig().getString(
                    "messages.chatlog-empty",
                    "&7Сообщений игрока &e{player}&7 не найдено.")
                    .replace("{player}", name)));
            return true;
        }

        sender.sendMessage(Util.color(plugin.getConfig().getString(
                "messages.chatlog-header",
                "&6Сообщения &e{player}&6 (&e{count}&6):")
                .replace("{player}", name)
                .replace("{count}", String.valueOf(entries.size()))));

        for (ChatLog.Entry entry : entries) {
            sender.sendMessage(Util.color(formatLogEntry(entry)));
        }

        return true;
    }

    private String formatLogEntry(ChatLog.Entry entry) {
        String time = entry.timeText();

        if (entry.kind() == ChatLog.Kind.PRIVATE) {
            return plugin.getConfig().getString("messages.chatlog-entry-private",
                            "&8[{time}] &d[Ш] &f{from} &7-> &f{to}&7: &f{message}")
                    .replace("{time}", time)
                    .replace("{from}", entry.from())
                    .replace("{to}", entry.to() == null ? "" : entry.to())
                    .replace("{message}", entry.message());
        }

        boolean global = entry.kind() == ChatLog.Kind.GLOBAL;
        String format = plugin.getConfig().getString(
                global ? "messages.chatlog-entry-global" : "messages.chatlog-entry-local",
                global ? "&8[{time}] &b[Г] &f{player}&7: &f{message}"
                        : "&8[{time}] &7[Л] &f{player}&7: &f{message}");

        return format.replace("{time}", time)
                .replace("{player}", entry.from())
                .replace("{message}", entry.message());
    }

    private String resolveIp(String argument) {
        if (Util.isValidIp(argument)) {
            return argument;
        }

        Player online = Bukkit.getPlayerExact(argument);

        if (online != null) {
            return plugin.storage().getIp(online);
        }

        OfflinePlayer offline = findOfflinePlayer(argument);

        if (offline != null && offline.getUniqueId() != null) {
            String lastIp = plugin.storage().getLastIp(offline.getUniqueId());

            if (lastIp != null && !lastIp.isEmpty()) {
                return lastIp;
            }
        }

        return null;
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer findOfflinePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);

        if (online != null) {
            return online;
        }

        try {
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);

            if (cached != null) {
                return cached;
            }

            return Bukkit.getOfflinePlayer(name);
        } catch (Throwable t) {
            return null;
        }
    }

    private boolean noPermission(CommandSender sender) {
        sender.sendMessage(Util.color(
                plugin.getConfig().getString("messages.no-permission", "&cНедостаточно прав.")
        ));
        return true;
    }

    private boolean playerOnly(CommandSender sender) {
        sender.sendMessage(Util.color(
                plugin.getConfig().getString("messages.not-player", "&cКоманда доступна только игроку.")
        ));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 0) {
            return Collections.emptyList();
        }

        String cmd = command.getName().toLowerCase(Locale.ROOT);

        if (args.length == 1) {
            switch (cmd) {
                case "pm":
                    if (sender.hasPermission("pichat.pm")) {
                        return filter(onlinePlayerNames(), args[0]);
                    }
                    return Collections.emptyList();

                case "ignore":
                    if (sender.hasPermission("pichat.ignore")) {
                        return filter(onlinePlayerNames(), args[0]);
                    }
                    return Collections.emptyList();

                case "spy":
                    if (sender.hasPermission("pichat.spy")) {
                        return filter(Arrays.asList("on", "off"), args[0]);
                    }
                    return Collections.emptyList();

                case "chatlog":
                    if (sender.hasPermission("pichat.chatlog") || sender.hasPermission("pichat.*")) {
                        return filter(onlinePlayerNames(), args[0]);
                    }
                    return Collections.emptyList();

                case "mute":
                case "tempmute":
                case "unmute":
                    if (sender.hasPermission("pichat.mute")
                            || sender.hasPermission("pichat.tempmute")
                            || sender.hasPermission("pichat.unmute")
                            || sender.hasPermission("pichat.*")) {
                        return filter(onlinePlayerNames(), args[0]);
                    }
                    return Collections.emptyList();

                case "muteip":
                case "tempmuteip":
                case "unmuteip":
                    if (sender.hasPermission("pichat.muteip")
                            || sender.hasPermission("pichat.tempmuteip")
                            || sender.hasPermission("pichat.unmuteip")
                            || sender.hasPermission("pichat.*")) {
                        return filter(onlinePlayerNames(), args[0]);
                    }
                    return Collections.emptyList();

                default:
                    return Collections.emptyList();
            }
        }

        if (args.length == 2) {
            if (cmd.equals("tempmute") || cmd.equals("tempmuteip")) {
                return filter(Arrays.asList("10s", "1m", "5m", "1h", "1d"), args[1]);
            }
        }

        return Collections.emptyList();
    }

    private List<String> onlinePlayerNames() {
        List<String> names = new ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            names.add(player.getName());
        }

        return names;
    }

    private List<String> filter(List<String> options, String token) {
        String lowerToken = token.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();

        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lowerToken)) {
                result.add(option);
            }
        }

        return result;
    }
}
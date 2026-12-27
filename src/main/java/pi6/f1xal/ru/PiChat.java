package pi6.f1xal.ru;

import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PiChat extends JavaPlugin {

    private Storage storage;
    private ChatManager chatManager;
    private ChatLog chatLog;
    private DiscordHook discordHook;
    private LuckPermsHook luckPermsHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.storage = new Storage(this);
        this.storage.load();

        if (getServer().getPluginManager().getPlugin("LuckPerms") != null) {
            this.luckPermsHook = new LuckPermsHook();

            if (luckPermsHook.isEnabled()) {
                getLogger().info("LuckPerms hook enabled.");
            } else {
                getLogger().warning("LuckPerms found, but hook could not be enabled.");
            }
        }

        this.chatManager = new ChatManager(this);
        this.chatLog = new ChatLog(this);

        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinQuitListener(this), this);

        PiChatCommands commandHandler = new PiChatCommands(this);

        String[] commands = new String[]{
                "pm",
                "global",
                "ignore",
                "spy",
                "mute",
                "unmute",
                "tempmute",
                "muteip",
                "unmuteip",
                "tempmuteip",
                "chatlog"
        };

        for (String commandName : commands) {
            PluginCommand command = getCommand(commandName);
            if (command != null) {
                command.setExecutor(commandHandler);
                command.setTabCompleter(commandHandler);
            }
        }

        boolean discordEnabled = getConfig().getBoolean("discord.enabled", true);

        if (discordEnabled && getServer().getPluginManager().getPlugin("DiscordSRV") != null) {
            this.discordHook = new DiscordHook();

            if (discordHook.isEnabled()) {
                getLogger().info("DiscordSRV hook enabled.");
            } else {
                getLogger().warning("DiscordSRV found, but hook could not be enabled.");
            }
        }

        pi6.f1xal.lib.Startup.printManaged(this, "PiChat", new String[]{});
    }

    @Override
    public void onDisable() {
        if (chatLog != null) {
            chatLog.close();
        }
        if (storage != null) {
            storage.close();
        }
        pi6.f1xal.lib.Startup.printDisable("PiChat");
    }

    public Storage storage() {
        return storage;
    }

    public ChatManager chat() {
        return chatManager;
    }

    public ChatLog chatLog() {
        return chatLog;
    }

    public DiscordHook discord() {
        return discordHook;
    }

    public LuckPermsHook luckPerms() {
        return luckPermsHook;
    }

    public String getPrefix(Player player) {
        if (luckPermsHook == null || !luckPermsHook.isEnabled()) {
            return "";
        }

        String prefix = luckPermsHook.getPrefix(player);

        if (prefix == null) {
            return "";
        }

        if (!prefix.isEmpty() && !prefix.endsWith(" ")) {
            prefix = prefix + " ";
        }

        return prefix;
    }

    public String resolveDiscordChannel(String specificKey) {
        String specific = getConfig().getString(specificKey, "");

        if (specific != null && !specific.trim().isEmpty()) {
            return specific.trim();
        }

        String defaultChannel = getConfig().getString("discord.default-channel-id", "");

        if (defaultChannel == null) {
            return "";
        }

        return defaultChannel.trim();
    }
}
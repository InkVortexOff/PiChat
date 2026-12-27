package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.logging.Level;

public class Storage {

    private final PiChat plugin;
    private Connection connection;

    public Storage(PiChat plugin) {
        this.plugin = plugin;
    }

    public synchronized void load() {
        ensureConnection();
        createTables();
        cleanupExpiredMutes();
    }

    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private void ensureConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                return;
            }
        } catch (SQLException ignored) {
        }

        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            plugin.getLogger().severe("SQLite JDBC driver not found.");
            return;
        }

        File file = new File(plugin.getDataFolder(), "data.db");

        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath() + "?busy_timeout=3000");
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not connect to SQLite database", e);
        }
    }

    private void createTables() {
        if (connection == null) {
            return;
        }

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS pichat_players (" +
                            "uuid TEXT PRIMARY KEY, " +
                            "name TEXT, " +
                            "first_join INTEGER, " +
                            "last_ip TEXT, " +
                            "spy INTEGER DEFAULT 0" +
                            ")"
            );

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS pichat_ignores (" +
                            "player_uuid TEXT NOT NULL, " +
                            "ignored_uuid TEXT NOT NULL, " +
                            "PRIMARY KEY(player_uuid, ignored_uuid)" +
                            ")"
            );

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS pichat_mutes (" +
                            "uuid TEXT PRIMARY KEY, " +
                            "expires INTEGER, " +
                            "reason TEXT" +
                            ")"
            );

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS pichat_ip_mutes (" +
                            "ip TEXT PRIMARY KEY, " +
                            "expires INTEGER, " +
                            "reason TEXT" +
                            ")"
            );
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not create SQLite tables", e);
        }
    }

    private void cleanupExpiredMutes() {
        if (connection == null) {
            return;
        }

        long now = System.currentTimeMillis();

        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM pichat_mutes WHERE expires > 0 AND expires <= ?"
        )) {
            ps.setLong(1, now);
            int deleted = ps.executeUpdate();
            if (deleted > 0) {
                plugin.getLogger().info("Cleaned up " + deleted + " expired player mutes.");
            }
        } catch (SQLException ignored) {
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM pichat_ip_mutes WHERE expires > 0 AND expires <= ?"
        )) {
            ps.setLong(1, now);
            int deleted = ps.executeUpdate();
            if (deleted > 0) {
                plugin.getLogger().info("Cleaned up " + deleted + " expired IP mutes.");
            }
        } catch (SQLException ignored) {
        }
    }

    public synchronized boolean registerJoin(Player player) {
        ensureConnection();

        if (connection == null) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        String name = player.getName();
        String ip = getIp(player);
        long now = System.currentTimeMillis();

        try (PreparedStatement select = connection.prepareStatement(
                "SELECT first_join FROM pichat_players WHERE uuid = ?"
        )) {
            select.setString(1, uuid.toString());

            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    long firstJoin = rs.getLong("first_join");
                    boolean first = firstJoin <= 0;

                    if (first) {
                        try (PreparedStatement update = connection.prepareStatement(
                                "UPDATE pichat_players SET name = ?, first_join = ?, last_ip = ? WHERE uuid = ?"
                        )) {
                            update.setString(1, name);
                            update.setLong(2, now);
                            update.setString(3, ip);
                            update.setString(4, uuid.toString());
                            update.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement update = connection.prepareStatement(
                                "UPDATE pichat_players SET name = ?, last_ip = ? WHERE uuid = ?"
                        )) {
                            update.setString(1, name);
                            update.setString(2, ip);
                            update.setString(3, uuid.toString());
                            update.executeUpdate();
                        }
                    }

                    return first;
                } else {
                    try (PreparedStatement insert = connection.prepareStatement(
                            "INSERT INTO pichat_players(uuid, name, first_join, last_ip, spy) VALUES(?, ?, ?, ?, 0)"
                    )) {
                        insert.setString(1, uuid.toString());
                        insert.setString(2, name);
                        insert.setLong(3, now);
                        insert.setString(4, ip);
                        insert.executeUpdate();
                    }

                    return true;
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not register player join", e);
            return false;
        }
    }

    public synchronized String getIp(Player player) {
        if (player == null || player.getAddress() == null || player.getAddress().getAddress() == null) {
            return null;
        }

        return player.getAddress().getAddress().getHostAddress();
    }

    public synchronized String getLastIp(UUID uuid) {
        ensureConnection();

        if (connection == null) {
            return null;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT last_ip FROM pichat_players WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("last_ip");
                }
            }
        } catch (SQLException ignored) {
        }

        return null;
    }

    public synchronized boolean toggleIgnore(UUID player, UUID target) {
        ensureConnection();

        if (connection == null) {
            return false;
        }

        if (isIgnoringInternal(player, target)) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM pichat_ignores WHERE player_uuid = ? AND ignored_uuid = ?"
            )) {
                ps.setString(1, player.toString());
                ps.setString(2, target.toString());
                ps.executeUpdate();
            } catch (SQLException ignored) {
            }

            return false;
        } else {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO pichat_ignores(player_uuid, ignored_uuid) VALUES(?, ?)"
            )) {
                ps.setString(1, player.toString());
                ps.setString(2, target.toString());
                ps.executeUpdate();
            } catch (SQLException ignored) {
            }

            return true;
        }
    }

    public synchronized boolean isIgnoring(UUID player, UUID target) {
        ensureConnection();

        if (connection == null) {
            return false;
        }

        return isIgnoringInternal(player, target);
    }

    private boolean isIgnoringInternal(UUID player, UUID target) {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM pichat_ignores WHERE player_uuid = ? AND ignored_uuid = ?"
        )) {
            ps.setString(1, player.toString());
            ps.setString(2, target.toString());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public synchronized boolean setSpy(UUID uuid, boolean value) {
        ensureConnection();

        if (connection == null) {
            return value;
        }

        ensurePlayerRow(uuid);

        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE pichat_players SET spy = ? WHERE uuid = ?"
        )) {
            ps.setInt(1, value ? 1 : 0);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }

        return value;
    }

    public synchronized boolean toggleSpy(UUID uuid) {
        boolean current = isSpy(uuid);
        boolean next = !current;

        setSpy(uuid, next);

        return next;
    }

    public synchronized boolean isSpy(UUID uuid) {
        ensureConnection();

        if (connection == null) {
            return false;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT spy FROM pichat_players WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("spy") == 1;
                }
            }
        } catch (SQLException ignored) {
        }

        return false;
    }

    private void ensurePlayerRow(UUID uuid) {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR IGNORE INTO pichat_players(uuid, name, first_join, last_ip, spy) VALUES(?, '', 0, '', 0)"
        )) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public synchronized void setMuted(UUID uuid, long expires, String reason) {
        ensureConnection();

        if (connection == null) {
            return;
        }

        String finalReason = (reason == null || reason.isEmpty()) ? "Не указана" : reason;

        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR REPLACE INTO pichat_mutes(uuid, expires, reason) VALUES(?, ?, ?)"
        )) {
            ps.setString(1, uuid.toString());
            ps.setLong(2, expires);
            ps.setString(3, finalReason);
            ps.executeUpdate();

            plugin.getLogger().info("Mute set for UUID " + uuid + ", expires=" + expires + ", reason=" + finalReason);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not set mute for " + uuid, e);
        }
    }

    public synchronized void unmute(UUID uuid) {
        ensureConnection();

        if (connection == null) {
            return;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM pichat_mutes WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());
            int deleted = ps.executeUpdate();

            plugin.getLogger().info("Unmute for UUID " + uuid + ", deleted=" + deleted);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not unmute " + uuid, e);
        }
    }

    public synchronized boolean isMuted(UUID uuid) {
        ensureConnection();

        if (connection == null) {
            return false;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT expires FROM pichat_mutes WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long expires = rs.getLong("expires");
                    long now = System.currentTimeMillis();

                    boolean muted = (expires <= 0) || (expires > now);

                    plugin.getLogger().info("isMuted check for " + uuid + ": expires=" + expires + ", now=" + now + ", result=" + muted);

                    return muted;
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Could not check mute status for " + uuid, e);
        }

        return false;
    }

    public synchronized String getMuteReason(UUID uuid) {
        ensureConnection();

        if (connection == null) {
            return "Не указана";
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT reason FROM pichat_mutes WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String reason = rs.getString("reason");
                    return (reason == null || reason.isEmpty()) ? "Не указана" : reason;
                }
            }
        } catch (SQLException ignored) {
        }

        return "Не указана";
    }

    public synchronized long getMuteRemaining(UUID uuid) {
        long expires = getMuteExpires(uuid);

        if (expires <= 0) {
            return -1;
        }

        return Math.max(0, expires - System.currentTimeMillis());
    }

    private long getMuteExpires(UUID uuid) {
        ensureConnection();

        if (connection == null) {
            return 0;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT expires FROM pichat_mutes WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("expires");
                }
            }
        } catch (SQLException ignored) {
        }

        return 0;
    }

    public synchronized void muteIp(String ip, long expires, String reason) {
        if (ip == null || ip.isEmpty()) {
            return;
        }

        ensureConnection();

        if (connection == null) {
            return;
        }

        String finalReason = (reason == null || reason.isEmpty()) ? "Не указана" : reason;

        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR REPLACE INTO pichat_ip_mutes(ip, expires, reason) VALUES(?, ?, ?)"
        )) {
            ps.setString(1, ip);
            ps.setLong(2, expires);
            ps.setString(3, finalReason);
            ps.executeUpdate();

            plugin.getLogger().info("IP mute set for " + ip + ", expires=" + expires);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not set IP mute for " + ip, e);
        }
    }

    public synchronized void unmuteIp(String ip) {
        if (ip == null || ip.isEmpty()) {
            return;
        }

        ensureConnection();

        if (connection == null) {
            return;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM pichat_ip_mutes WHERE ip = ?"
        )) {
            ps.setString(1, ip);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public synchronized boolean isIpMuted(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }

        ensureConnection();

        if (connection == null) {
            return false;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT expires FROM pichat_ip_mutes WHERE ip = ?"
        )) {
            ps.setString(1, ip);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long expires = rs.getLong("expires");
                    return (expires <= 0) || (expires > System.currentTimeMillis());
                }
            }
        } catch (SQLException ignored) {
        }

        return false;
    }

    public synchronized String getIpMuteReason(String ip) {
        if (ip == null || ip.isEmpty()) {
            return "Не указана";
        }

        ensureConnection();

        if (connection == null) {
            return "Не указана";
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT reason FROM pichat_ip_mutes WHERE ip = ?"
        )) {
            ps.setString(1, ip);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String reason = rs.getString("reason");
                    return (reason == null || reason.isEmpty()) ? "Не указана" : reason;
                }
            }
        } catch (SQLException ignored) {
        }

        return "Не указана";
    }

    public synchronized long getIpMuteRemaining(String ip) {
        long expires = getIpMuteExpires(ip);

        if (expires <= 0) {
            return -1;
        }

        return Math.max(0, expires - System.currentTimeMillis());
    }

    private long getIpMuteExpires(String ip) {
        if (ip == null || ip.isEmpty()) {
            return 0;
        }

        ensureConnection();

        if (connection == null) {
            return 0;
        }

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT expires FROM pichat_ip_mutes WHERE ip = ?"
        )) {
            ps.setString(1, ip);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("expires");
                }
            }
        } catch (SQLException ignored) {
        }

        return 0;
    }

    public synchronized String getPublicChatBlockReason(Player player) {
        if (player.hasPermission("pichat.bypass")) {
            return null;
        }

        UUID uuid = player.getUniqueId();

        if (isMuted(uuid)) {
            String msg = plugin.getConfig().getString("messages.muted", "&cВы заглушены.");
            long remaining = getMuteRemaining(uuid);

            return Util.color(msg
                    .replace("{reason}", getMuteReason(uuid))
                    .replace("{time}", remaining < 0 ? "навсегда" : Util.formatMillis(remaining)));
        }

        String ip = getIp(player);

        if (ip != null && isIpMuted(ip)) {
            String msg = plugin.getConfig().getString("messages.ip-muted", "&cВаш IP заглушен.");
            long remaining = getIpMuteRemaining(ip);

            return Util.color(msg
                    .replace("{reason}", getIpMuteReason(ip))
                    .replace("{time}", remaining < 0 ? "навсегда" : Util.formatMillis(remaining)));
        }

        int requiredMinutes = plugin.getConfig().getInt("settings.required-playtime-minutes", 5);

        if (!hasRequiredPlaytime(player, requiredMinutes)) {
            String msg = plugin.getConfig().getString(
                    "messages.playtime-required",
                    "&cЧтобы писать в чат, отыграйте минимум {minutes} мин."
            );

            return Util.color(msg.replace("{minutes}", String.valueOf(requiredMinutes)));
        }

        return null;
    }

    public synchronized String getPrivateMessageBlockReason(Player player) {
        if (player.hasPermission("pichat.bypass")) {
            return null;
        }

        UUID uuid = player.getUniqueId();

        if (isMuted(uuid)) {
            String msg = plugin.getConfig().getString("messages.muted", "&cВы заглушены.");
            long remaining = getMuteRemaining(uuid);

            return Util.color(msg
                    .replace("{reason}", getMuteReason(uuid))
                    .replace("{time}", remaining < 0 ? "навсегда" : Util.formatMillis(remaining)));
        }

        String ip = getIp(player);

        if (ip != null && isIpMuted(ip)) {
            String msg = plugin.getConfig().getString("messages.ip-muted", "&cВаш IP заглушен.");
            long remaining = getIpMuteRemaining(ip);

            return Util.color(msg
                    .replace("{reason}", getIpMuteReason(ip))
                    .replace("{time}", remaining < 0 ? "навсегда" : Util.formatMillis(remaining)));
        }

        return null;
    }

    private boolean hasRequiredPlaytime(Player player, int minutes) {
        try {
            int ticks = player.getStatistic(Statistic.PLAY_ONE_MINUTE);
            return ticks >= minutes * 60 * 20;
        } catch (Throwable t) {
            return true;
        }
    }
}
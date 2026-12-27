package pi6.f1xal.ru;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

 
                                                               
                                                     
 
public final class ChatLog {

    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yy-MM-dd");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("HH-mm-ss");
    private static final DateTimeFormatter CHAT_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    public enum Kind {
        GLOBAL("[G]"),
        LOCAL("[L]"),
        PRIVATE("[PM]");

        private final String mark;

        Kind(String mark) {
            this.mark = mark;
        }

        public String mark() {
            return mark;
        }
    }

    public record Entry(long time, Kind kind, String from, String to, String message) {

        public String timeText() {
            return CHAT_TIME.format(LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(time), java.time.ZoneId.systemDefault()));
        }
    }

    private final PiChat plugin;
    private final boolean enabled;
    private final boolean logLocal;
    private final boolean logGlobal;
    private final boolean logWhispers;
    private final File folder;
    private final int capacity;
    private final Deque<Entry> recent = new ArrayDeque<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "PiChat-Log");
        thread.setDaemon(true);
        return thread;
    });

    public ChatLog(PiChat plugin) {
        this.plugin = plugin;
        this.enabled = plugin.getConfig().getBoolean("logging.enabled", true);
        this.logLocal = plugin.getConfig().getBoolean("logging.log-local", true);
        this.logGlobal = plugin.getConfig().getBoolean("logging.log-global", true);
        this.logWhispers = plugin.getConfig().getBoolean("logging.log-whispers", true);
        this.capacity = Math.max(50, plugin.getConfig().getInt("logging.memory-size", 1000));
        this.folder = new File(plugin.getDataFolder(),
                plugin.getConfig().getString("logging.folder", "logs"));
    }

    public void global(String player, String message) {
        if (logGlobal) {
            add(Kind.GLOBAL, player, null, message);
        }
    }

    public void local(String player, String message) {
        if (logLocal) {
            add(Kind.LOCAL, player, null, message);
        }
    }

    public void whisper(String from, String to, String message) {
        if (logWhispers) {
            add(Kind.PRIVATE, from, to, message);
        }
    }

    private void add(Kind kind, String from, String to, String message) {
        if (!enabled || from == null || message == null) {
            return;
        }
        Entry entry = new Entry(System.currentTimeMillis(), kind, from, to, message);
        synchronized (recent) {
            recent.addLast(entry);
            while (recent.size() > capacity) {
                recent.removeFirst();
            }
        }
        String line = formatLine(entry, FILE_TIME.format(LocalDateTime.now()));
        io.execute(() -> append(line));
    }

    private String formatLine(Entry entry, String time) {
        StringBuilder builder = new StringBuilder(128);
        builder.append('[').append(time).append("] ").append(entry.kind().mark()).append(' ');
        builder.append(entry.from());
        if (entry.to() != null) {
            builder.append(" -> ").append(entry.to());
        }
        builder.append(": ").append(entry.message());
        return builder.toString();
    }

    private void append(String line) {
        try {
            Files.createDirectories(folder.toPath());
            Path path = new File(folder,
                    "log-" + FILE_DATE.format(LocalDateTime.now()) + ".txt").toPath();
            Files.writeString(path, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException exception) {
            plugin.getLogger().warning("Не удалось записать лог чата: " + exception.getMessage());
        }
    }

                                                                               
    public List<Entry> recentFor(String playerName, int limit) {
        if (playerName == null || playerName.isBlank() || limit <= 0) {
            return List.of();
        }
        List<Entry> matched = new ArrayList<>();
        synchronized (recent) {
            var iterator = recent.descendingIterator();
            while (iterator.hasNext() && matched.size() < limit) {
                Entry entry = iterator.next();
                boolean from = entry.from().equalsIgnoreCase(playerName);
                boolean to = entry.to() != null && entry.to().equalsIgnoreCase(playerName);
                if (from || to) {
                    matched.add(entry);
                }
            }
        }
        List<Entry> ordered = new ArrayList<>(matched.size());
        for (int i = matched.size() - 1; i >= 0; i--) {
            ordered.add(matched.get(i));
        }
        return ordered;
    }

                                                    
    public List<Entry> recent(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        List<Entry> collected = new ArrayList<>();
        synchronized (recent) {
            var iterator = recent.descendingIterator();
            while (iterator.hasNext() && collected.size() < limit) {
                collected.add(iterator.next());
            }
        }
        List<Entry> ordered = new ArrayList<>(collected.size());
        for (int i = collected.size() - 1; i >= 0; i--) {
            ordered.add(collected.get(i));
        }
        return ordered;
    }

    public void close() {
        io.shutdown();
    }
}

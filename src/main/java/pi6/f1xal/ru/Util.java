package pi6.f1xal.ru;

import org.bukkit.ChatColor;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Util {

    private static final Pattern DURATION_PATTERN = Pattern.compile("(\\d+)([smhdw])");

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|[01]?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d?\\d)$"
    );

    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private Util() {
    }

    public static String color(String message) {
        if (message == null) {
            return "";
        }

        Matcher matcher = HEX_COLOR_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String hex = matcher.group(1);

            StringBuilder replacement = new StringBuilder("§x");

            for (char character : hex.toCharArray()) {
                replacement.append('§').append(character);
            }

            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.toString()));
        }

        matcher.appendTail(buffer);

        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    public static long parseDuration(String input) {
        if (input == null) {
            throw new IllegalArgumentException("Duration is null");
        }

        String normalized = input.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        long total = 0;
        boolean found = false;

        Matcher matcher = DURATION_PATTERN.matcher(normalized);

        while (matcher.find()) {
            found = true;

            long value = Long.parseLong(matcher.group(1));
            char unit = matcher.group(2).charAt(0);

            switch (unit) {
                case 's':
                    total += value * 1000L;
                    break;
                case 'm':
                    total += value * 60_000L;
                    break;
                case 'h':
                    total += value * 3_600_000L;
                    break;
                case 'd':
                    total += value * 86_400_000L;
                    break;
                case 'w':
                    total += value * 604_800_000L;
                    break;
                default:
                    break;
            }
        }

        if (!found) {
            try {
                total = Long.parseLong(normalized) * 1000L;
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Bad duration");
            }
        }

        if (total <= 0) {
            throw new IllegalArgumentException("Duration must be positive");
        }

        return total;
    }

    public static String formatMillis(long millis) {
        if (millis < 0) {
            return "навсегда";
        }

        long seconds = millis / 1000;

        long days = seconds / 86400;
        seconds %= 86400;

        long hours = seconds / 3600;
        seconds %= 3600;

        long minutes = seconds / 60;
        seconds %= 60;

        StringBuilder builder = new StringBuilder();

        if (days > 0) builder.append(days).append("д ");
        if (hours > 0) builder.append(hours).append("ч ");
        if (minutes > 0) builder.append(minutes).append("м ");

        if (seconds > 0 || builder.length() == 0) {
            builder.append(seconds).append("с");
        }

        return builder.toString().trim();
    }

    public static boolean isValidIp(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }

        if (IPV4_PATTERN.matcher(input).matches()) {
            return true;
        }

        return input.contains(":") && input.matches("^[0-9a-fA-F:]+$");
    }
}
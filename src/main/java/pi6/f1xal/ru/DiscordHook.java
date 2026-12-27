package pi6.f1xal.ru;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DiscordHook {

    private Object mainChannel;
    private Object jda;

    private boolean enabled = false;

    private final Map<String, Object> channelCache = new ConcurrentHashMap<>();

    public DiscordHook() {
        try {
            Class<?> discordSrvClass = Class.forName("github.scarsz.discordsrv.DiscordSRV");
            Object discordPlugin = discordSrvClass.getMethod("getPlugin").invoke(null);

            try {
                this.jda = discordSrvClass.getMethod("getJda").invoke(discordPlugin);
            } catch (Throwable ignored) {
            }

            try {
                this.mainChannel = discordSrvClass.getMethod("getMainTextChannel").invoke(discordPlugin);
            } catch (Throwable ignored) {
            }

            this.enabled = mainChannel != null || jda != null;
        } catch (Throwable t) {
            this.enabled = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void send(String channelId, String message) {
        if (!enabled) {
            return;
        }

        Object channel = getChannel(channelId);

        if (channel == null) {
            return;
        }

        sendToChannel(channel, message);
    }

    private Object getChannel(String channelId) {
        if (channelId == null || channelId.trim().isEmpty()) {
            return mainChannel;
        }

        Object cached = channelCache.get(channelId);

        if (cached != null) {
            return cached;
        }

        Object channel = null;

        if (jda != null) {
            try {
                Method method = jda.getClass().getMethod("getTextChannelById", String.class);
                channel = method.invoke(jda, channelId);
            } catch (Throwable ignored) {
            }

            if (channel == null) {
                try {
                    long id = Long.parseLong(channelId);
                    Method method = jda.getClass().getMethod("getTextChannelById", long.class);
                    channel = method.invoke(jda, id);
                } catch (Throwable ignored) {
                }
            }
        }

        if (channel == null) {
            channel = mainChannel;
        }

        if (channel != null) {
            channelCache.put(channelId, channel);
        }

        return channel;
    }

    private void sendToChannel(Object channel, String message) {
        try {
            Method sendMethod = findSendMessageMethod(channel);

            if (sendMethod == null) {
                return;
            }

            Object action = sendMethod.invoke(channel, message);

            if (action == null) {
                return;
            }

            Method queueMethod = findQueueMethod(action);

            if (queueMethod != null) {
                queueMethod.invoke(action);
            }
        } catch (Throwable ignored) {
        }
    }

    private Method findSendMessageMethod(Object object) {
        for (Method method : object.getClass().getMethods()) {
            if (!method.getName().equals("sendMessage")) {
                continue;
            }

            if (method.getParameterCount() != 1) {
                continue;
            }

            if (method.getParameterTypes()[0].isAssignableFrom(String.class)) {
                return method;
            }
        }

        return null;
    }

    private Method findQueueMethod(Object object) {
        for (Method method : object.getClass().getMethods()) {
            if (method.getName().equals("queue") && method.getParameterCount() == 0) {
                return method;
            }
        }

        return null;
    }
}
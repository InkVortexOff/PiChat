package pi6.f1xal.ru;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.entity.Player;

public class LuckPermsHook {

    private LuckPerms api;
    private boolean enabled = false;

    public LuckPermsHook() {
        try {
            this.api = LuckPermsProvider.get();
            this.enabled = api != null;
        } catch (Throwable t) {
            this.enabled = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getPrefix(Player player) {
        if (!enabled || api == null) {
            return "";
        }

        try {
            User user = api.getUserManager().getUser(player.getUniqueId());

            if (user == null) {
                return "";
            }

            String prefix = user.getCachedData().getMetaData().getPrefix();

            if (prefix == null) {
                return "";
            }

            return Util.color(prefix);
        } catch (Throwable t) {
            return "";
        }
    }
}
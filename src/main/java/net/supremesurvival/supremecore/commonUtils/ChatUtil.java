package net.supremesurvival.supremecore.commonUtils;

import net.supremesurvival.supremecore.SupremeCore;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class ChatUtil {
    private final SupremeCore plugin;
    public ChatUtil(SupremeCore plugin){
        this.plugin = plugin;
    }
    public boolean isPlaceholderAPIEnabled() {
        return plugin != null && plugin.placeholderAPI;
    }
    public String formatCC(String msg){
        if (msg == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&',msg);
    }

    public void sendActionbar(String msg, Player player){
        player.sendActionBar(msg);
    }

    public String setPlaceholders(String s) {
        if (s == null) {
            return "";
        }
        if (s.contains("%online%")) {
            s = s.replace("%online%", String.valueOf(Bukkit.getServer().getOnlinePlayers().size()));
        }

        return s;
    }
}

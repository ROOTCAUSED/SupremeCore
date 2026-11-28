package net.supremesurvival.supremecore.commonUtils.intervalAnnouncer;


import java.util.Iterator;

import net.supremesurvival.supremecore.commonUtils.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class AnnounceTask implements Runnable {
    private final IntervalAnnouncer announcer;
    private final String msg;
    final static String handle = "Announcer";
    public AnnounceTask(IntervalAnnouncer instance, String msg) {
        this.announcer = instance;
        this.msg = msg;
    }

    public void run() {
        int l = IntervalAnnouncer.announcementLength;
        Iterator<? extends Player> var3 = Bukkit.getServer().getOnlinePlayers().iterator();

        while(var3.hasNext()) {
            Player p = var3.next();
            try {
                (new PlayerMsgTask(p, this.msg, l)).runTaskTimer(this.announcer.plugin, 1L, 10L);
            } catch (IllegalStateException | IllegalArgumentException exception) {
                Logger.sendMessage(exception.toString(), Logger.LogType.ERR, handle);
            }
        }

    }
}

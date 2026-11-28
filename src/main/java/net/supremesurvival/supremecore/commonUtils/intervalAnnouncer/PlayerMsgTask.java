package net.supremesurvival.supremecore.commonUtils.intervalAnnouncer;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;

public class PlayerMsgTask extends BukkitRunnable {
    private static final long PERIOD_TICKS = 10L;
    private static final int RUNS_PER_SECOND = (int) (20L / PERIOD_TICKS);

    private int remainingRuns;
    private final String msg;
    private final Player p;
    private final String name;

    public PlayerMsgTask(Player player, String msg, int seconds) {
        this.msg = msg;
        this.p = player;
        this.remainingRuns = Math.max(1, seconds) * RUNS_PER_SECOND;
        this.name = player != null ? player.getName() : null;
    }

    int getRemainingRuns() {
        return remainingRuns;
    }

    public void registerAndSchedule(Plugin plugin) {
        if (this.name == null) {
            return;
        }
        if (IntervalAnnouncer.sending == null) {
            IntervalAnnouncer.sending = new HashMap<>();
        }
        PlayerMsgTask existing = IntervalAnnouncer.sending.get(this.name);
        if (existing != null && existing != this) {
            try {
                existing.cancel();
            } catch (IllegalStateException ignored) {
            }
        }
        IntervalAnnouncer.sending.put(this.name, this);
        try {
            this.runTaskTimer(plugin, 1L, PERIOD_TICKS);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            IntervalAnnouncer.sending.remove(this.name, this);
            throw ex;
        }
    }

    @Override
    public void run() {
        if (IntervalAnnouncer.sending == null) {
            IntervalAnnouncer.sending = new HashMap<>();
        }

        if (this.p == null || !this.p.isOnline()) {
            IntervalAnnouncer.sending.remove(this.name, this);
            this.cancel();
            return;
        }
        if (IntervalAnnouncer.minechat != null && IntervalAnnouncer.minechat.contains(this.name)) {
            IntervalAnnouncer.sending.remove(this.name, this);
            this.cancel();
            return;
        }

        if (this.remainingRuns > 0) {
            IntervalAnnouncer.sendAnnouncement(this.p, this.msg);
            --this.remainingRuns;
        }
        if (this.remainingRuns <= 0) {
            IntervalAnnouncer.sending.remove(this.name, this);
            this.cancel();
        }
    }
}

package net.supremesurvival.supremecore.commonUtils.intervalAnnouncer;

import net.supremesurvival.supremecore.SupremeCore;
import net.supremesurvival.supremecore.commonUtils.fileHandler.ConfigUtility;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IntervalAnnouncer {
    protected static Map<String, PlayerMsgTask> sending;
    protected static int rLast;
    protected static int count;
    protected static boolean random;
    protected static List<String> announcements;
    protected static int announceInterval;
    protected static int announcementLength;
    protected static boolean announceOnJoin;
    protected static String joinMessage;
    protected static boolean disableSounds;
    protected static List<String> minechat;
    protected static BukkitTask iTask;
    private final ActionCommands commands = new ActionCommands(this);
    private static ActionManager actionManager;
    protected static boolean placeholderAPI;
    SupremeCore plugin;
    private static FileConfiguration cfg;

    public IntervalAnnouncer(SupremeCore plugin){
        this.plugin = plugin;
    }

    public void enable(){
        cfg = ConfigUtility.getModuleConfig("Announcer");
        actionManager = new ActionManager();
        placeholderAPI = plugin.placeholderAPI;
        sending = new HashMap<>();
        //Minechat is an android ios app that allows users to chat by logging into the game, they do not have a display and cant be served action bar announcements. Can look into a playermsg alternative, but is it worth it? nah.
        minechat = new ArrayList<>();
        this.loadSettings();
        this.plugin.getCommand("Announcer").setExecutor(this.commands);
        if (cfg.getBoolean("announcer_enabled", true)) {
            this.startAnnouncements();
        }
    }

    public void rello(){
        this.reload();
    }

    public void reload(){
        this.stopAnnouncements();
        cfg = ConfigUtility.reloadModuleConfig("Announcer");
        this.loadSettings();
        if (cfg.getBoolean("announcer_enabled", true)) {
            this.startAnnouncements();
        }
    }

    public void disable(){
        this.stopAnnouncements();
        if (sending != null) {
            for (PlayerMsgTask task : sending.values()) {
                if (task != null) {
                    task.cancel();
                }
            }
            sending.clear();
        }
    }

    private void loadSettings() {
        random = cfg.getBoolean("announcer_random");
        announcements = cfg.getStringList("announcements");
        announceInterval = cfg.getInt("announce_interval");
        announceOnJoin = cfg.getBoolean("announce_on_join");
        joinMessage = cfg.getString("join_announcement");
        disableSounds = cfg.getBoolean("disable_sounds");
        announcementLength = cfg.getInt("announcement_length");
    }

    protected void startAnnouncements() {
        if (iTask != null) {
            iTask.cancel();
            iTask = null;
        }
        // Scheduled synchronously on purpose: IntervalTask mutates the static
        // fields (announcements, count, rLast) which must never happen off the
        // main thread.
        long periodTicks = 20L * Math.max(1, announceInterval);
        iTask = this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, new IntervalTask(this), 1L, periodTicks);
    }

    protected void stopAnnouncements() {
        if (iTask != null) {
            iTask.cancel();
            iTask = null;
        }
    }

    public void saveAnnouncements() {
        cfg.set("announcements", announcements);
        try {
            cfg.save(ConfigUtility.getModuleConfigFile("Announcer"));
        } catch (IOException exception) {
            net.supremesurvival.supremecore.commonUtils.Logger.sendMessage(
                    "Could not save Announcer config: " + exception.getMessage(),
                    net.supremesurvival.supremecore.commonUtils.Logger.LogType.ERR, "Announcer");
        }
    }

    public static void sendAnnouncement(org.bukkit.entity.Player p, String msg) {
        if (actionManager == null || msg == null) {
            return;
        }
        actionManager.sendMessage(p, setPlaceholders(p, msg));
    }

    private static String setPlaceholders(org.bukkit.entity.Player p, String s) {
        if (s.contains("%player%")) {
            s = s.replace("%player%", p.getName());
        }

        if (s.contains("%online%")) {
            s = s.replace("%online%", String.valueOf(org.bukkit.Bukkit.getServer().getOnlinePlayers().size()));
        }

        return placeholderAPI ? me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(p, s) : s;
    }
}

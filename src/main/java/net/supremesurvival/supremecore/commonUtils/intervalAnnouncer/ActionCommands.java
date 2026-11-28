package net.supremesurvival.supremecore.commonUtils.intervalAnnouncer;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Instrument;
import org.bukkit.Note;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ActionCommands implements CommandExecutor {
    IntervalAnnouncer announcer;
    protected static List<String> stfu;

    public ActionCommands(IntervalAnnouncer announcer) {
        this.announcer = announcer;
        stfu = new ArrayList<>();
    }

    public void sms(CommandSender s, String msg) {
        s.sendMessage(ChatColor.translateAlternateColorCodes('&', msg));
    }

    static String joinArgs(String[] args, int startIndex) {
        return String.join(" ", Arrays.copyOfRange(args, startIndex, args.length));
    }

    private boolean isInt(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private void playSound(Player p) {
        if (!IntervalAnnouncer.disableSounds && (stfu == null || !stfu.contains(p.getName()))) {
            p.playNote(p.getLocation(), Instrument.PIANO, Note.natural(1, Note.Tone.C));
        }
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            this.sms(s, "&8&m-----------------------------------------------------");
            this.sms(s, "&b&lA&bction&8&lA&8nnouncer &fHelp &7- /aa help");
            this.sms(s, "&8&m-----------------------------------------------------");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help":
                return this.help(s);
            case "reload":
                return this.requires(s, "announcer.reload") && this.reload(s);
            case "stop":
                return this.requires(s, "announcer.stop") && this.stop(s);
            case "start":
                return this.requires(s, "announcer.start") && this.start(s);
            case "list":
                return this.requires(s, "announcer.list") && this.list(s);
            case "add":
                return this.requires(s, "announcer.add") && this.add(s, args);
            case "remove":
            case "delete":
                return this.requires(s, "announcer.remove") && this.remove(s, args);
            case "send":
            case "msg":
                return this.requires(s, "announcer.send") && this.send(s, args);
            case "announce":
            case "broadcast":
                return this.requires(s, "announcer.announce") && this.announce(s, args);
            case "pannounce":
            case "pbroadcast":
                return this.requires(s, "announcer.pannounce") && this.pannounce(s, args);
            case "quiet":
                return this.quiet(s);
            default:
                this.sms(s, "&cIncorrect usage! &7/aa help");
                return true;
        }
    }

    private boolean requires(CommandSender s, String permission) {
        if (!s.hasPermission(permission)) {
            this.sms(s, "&cYou dont have permission to do that!");
            return false;
        }
        return true;
    }

    private boolean help(CommandSender s) {
        this.sms(s, "&8&m-----------------------------------------------------");
        this.sms(s, "&bAnnouncer &fHelp");
        this.sms(s, "&c/aa announce <seconds> <message>");
        this.sms(s, "&fSend an ActionBar message to all online players");
        this.sms(s, "&c/aa pannounce <player> <seconds> <message>");
        this.sms(s, "&fSend an ActionBar message to the specified player");
        this.sms(s, "&c/aa list");
        this.sms(s, "&fList active announcements");
        this.sms(s, "&c/aa add <message>");
        this.sms(s, "&fAdd an announcement");
        this.sms(s, "&c/aa remove <index>");
        this.sms(s, "&fRemove an announcement from the specified index");
        this.sms(s, "&c/aa start");
        this.sms(s, "&fStart auto announcements");
        this.sms(s, "&c/aa stop");
        this.sms(s, "&fStop auto announcements");
        this.sms(s, "&c/aa reload");
        this.sms(s, "&fReload the Announcer configuration");
        if (s instanceof Player) {
            this.sms(s, "&c/aa quiet");
            this.sms(s, "&fToggle announcement sounds on/off");
        }
        this.sms(s, "&8&m-----------------------------------------------------");
        return true;
    }

    private boolean reload(CommandSender s) {
        this.announcer.rello();
        this.sms(s, "&bAnnouncer &bconfiguration reloaded!");
        return true;
    }

    private boolean stop(CommandSender s) {
        boolean hasActiveTimed = IntervalAnnouncer.sending != null && !IntervalAnnouncer.sending.isEmpty();
        if (IntervalAnnouncer.iTask == null && !hasActiveTimed) {
            this.sms(s, "&cThere is no auto announcement currently running!");
        } else {
            this.announcer.disable();
            this.sms(s, "&bAuto announcements have been stopped");
        }
        return true;
    }

    private boolean start(CommandSender s) {
        if (IntervalAnnouncer.iTask != null) {
            this.sms(s, "&cThe auto announcement is already running!");
        } else {
            this.announcer.startAnnouncements();
            this.sms(s, "&bAuto announcements have been started");
        }
        return true;
    }

    private boolean list(CommandSender s) {
        this.sms(s, "&8&m-----------------------------------------------------");
        if (IntervalAnnouncer.announcements != null && !IntervalAnnouncer.announcements.isEmpty()) {
            this.sms(s, "&bActive announcements: &f" + IntervalAnnouncer.announcements.size());
            for (int i = 0; i < IntervalAnnouncer.announcements.size(); i++) {
                this.sms(s, (i + 1) + "&7: &r" + IntervalAnnouncer.announcements.get(i));
            }
        } else {
            this.sms(s, "&cThere are no active announcements!");
        }
        this.sms(s, "&8&m-----------------------------------------------------");
        return true;
    }

    private boolean add(CommandSender s, String[] args) {
        if (args.length < 2) {
            this.sms(s, "&cIncorrect usage! &b/aa add <message>");
            return true;
        }
        String msg = joinArgs(args, 1);
        IntervalAnnouncer.announcements.add(msg);
        this.announcer.saveAnnouncements();
        this.sms(s, "&bMessage was successfully added!");
        return true;
    }

    private boolean remove(CommandSender s, String[] args) {
        if (args.length < 2 || !this.isInt(args[1])) {
            this.sms(s, "&cIncorrect usage! &b/aa remove <index>");
            return true;
        }
        int index = Integer.parseInt(args[1]);
        if (index < 1 || index > IntervalAnnouncer.announcements.size()) {
            this.sms(s, "&cIncorrect entry! That entry did not exist!");
            return true;
        }
        IntervalAnnouncer.announcements.remove(index - 1);
        this.announcer.saveAnnouncements();
        this.sms(s, "&bMessage was successfully removed!");
        return true;
    }

    static String resolveAnnounceMessage(String[] args, int startIndex) {
        if (args.length == startIndex + 1 && IntervalAnnouncer.announcements != null) {
            try {
                int idx = Integer.parseInt(args[startIndex]);
                if (idx >= 0 && idx < IntervalAnnouncer.announcements.size()) {
                    return IntervalAnnouncer.announcements.get(idx);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return joinArgs(args, startIndex);
    }

    private boolean send(CommandSender s, String[] args) {
        if (args.length >= 4 && this.isInt(args[2])) {
            return this.pannounce(s, args);
        }
        if (args.length < 2 || !this.isInt(args[1])) {
            this.sms(s, "&cIncorrect usage! &b/aa send <index> &7or &b/aa send <player> <seconds> <message>");
            return true;
        }
        int index = Integer.parseInt(args[1]);
        if (index < 1 || index > IntervalAnnouncer.announcements.size()) {
            this.sms(s, "&cIncorrect entry! That entry did not exist!");
            return true;
        }
        String msg = IntervalAnnouncer.announcements.get(index - 1);
        for (Player p : Bukkit.getServer().getOnlinePlayers()) {
            IntervalAnnouncer.sendAnnouncement(p, msg);
        }
        this.sms(s, "&bAnnouncement sent!");
        return true;
    }

    private boolean announce(CommandSender s, String[] args) {
        if (args.length < 3 || !this.isInt(args[1])) {
            this.sms(s, "&cIncorrect usage! &b/aa announce <seconds> <index|message>");
            return true;
        }
        int seconds = Integer.parseInt(args[1]);
        if (seconds < 1) {
            this.sms(s, "&f" + args[1] + " &cis not a valid display time!");
            return true;
        }
        if (Bukkit.getServer().getOnlinePlayers().size() <= 0) {
            this.sms(s, "&cNo players online to announce to!");
            return true;
        }
        String msg = resolveAnnounceMessage(args, 2);
        for (Player p : Bukkit.getServer().getOnlinePlayers()) {
            this.playSound(p);
            ActionAPI.sendTimedPlayerAnnouncement(this.announcer.plugin, p, msg, seconds);
        }
        this.sms(s, "&bAnnouncement sent!");
        return true;
    }

    private boolean pannounce(CommandSender s, String[] args) {
        if (args.length < 4 || !this.isInt(args[2])) {
            this.sms(s, "&cIncorrect usage! &b/aa pannounce <player> <seconds> <message>");
            return true;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            this.sms(s, "&f" + args[1] + " &cis not online!");
            return true;
        }
        int seconds = Integer.parseInt(args[2]);
        if (seconds < 1) {
            this.sms(s, "&f" + args[2] + " &cis not a valid display time!");
            return true;
        }
        String msg = joinArgs(args, 3);
        this.playSound(target);
        ActionAPI.sendTimedPlayerAnnouncement(this.announcer.plugin, target, msg, seconds);
        this.sms(s, "&bMessage sent to &f" + target.getName());
        return true;
    }

    private boolean quiet(CommandSender s) {
        if (!(s instanceof Player)) {
            this.sms(s, "&cOnly players can toggle announcement sounds!");
            return true;
        }
        if (IntervalAnnouncer.disableSounds) {
            return true;
        }
        Player player = (Player) s;
        if (stfu == null) {
            stfu = new ArrayList<>();
        }
        if (stfu.contains(player.getName())) {
            stfu.remove(player.getName());
            this.playSound(player);
            IntervalAnnouncer.sendAnnouncement(player, "&bActionbar sounds &aEnabled&b!!");
        } else {
            stfu.add(player.getName());
            IntervalAnnouncer.sendAnnouncement(player, "&bActionbar sounds &7Disabled&b!");
        }
        return true;
    }
}

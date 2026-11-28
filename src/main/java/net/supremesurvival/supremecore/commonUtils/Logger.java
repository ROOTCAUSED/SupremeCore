package net.supremesurvival.supremecore.commonUtils;

import org.bukkit.Bukkit;

import java.util.logging.Level;

public class Logger {

    private Logger() {
    }

    public static void sendMessage(String message, LogType logType, String handle) {
        String formatted = formatMessage(message, logType, handle);
        if (Bukkit.getServer() != null && Bukkit.getConsoleSender() != null) {
            Bukkit.getConsoleSender().sendMessage(formatted);
        } else {
            Level level = switch (logType) {
                case ERR, CRIT -> Level.SEVERE;
                case WARN -> Level.WARNING;
                case INFO -> Level.INFO;
            };
            java.util.logging.Logger.getLogger("SupremeCore").log(level, formatted);
        }
    }

    static String formatMessage(String message, LogType logType, String handle) {
        String safeHandle = handle != null ? handle : "SupremeCore";
        String safeMessage = message != null ? message : "";
        return "[" + safeHandle + "][" + logType.name() + "] " + safeMessage;
    }

    public enum LogType {
        INFO,
        WARN,
        ERR,
        CRIT,
    }
}

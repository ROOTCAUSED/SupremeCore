package net.supremesurvival.supremecore.commonUtils;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.*;

class LoggerTest {

    @Test
    void formatsAllLogLevelsAndHandlesNulls() {
        assertEquals("[Test][INFO] hello", Logger.formatMessage("hello", Logger.LogType.INFO, "Test"));
        assertEquals("[Test][WARN] caution", Logger.formatMessage("caution", Logger.LogType.WARN, "Test"));
        assertEquals("[Test][ERR] fail", Logger.formatMessage("fail", Logger.LogType.ERR, "Test"));
        assertEquals("[Test][CRIT] boom", Logger.formatMessage("boom", Logger.LogType.CRIT, "Test"));
        assertEquals("[SupremeCore][INFO] ", Logger.formatMessage(null, Logger.LogType.INFO, null));
    }

    @Test
    void emitsAllLogTypesIncludingWarnAndCritWithoutBukkitServer() {
        java.util.logging.Logger jul = java.util.logging.Logger.getLogger("SupremeCore");
        List<LogRecord> records = new ArrayList<>();
        Handler capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };

        jul.addHandler(capture);
        try {
            Logger.sendMessage("info-msg", Logger.LogType.INFO, "H");
            Logger.sendMessage("warn-msg", Logger.LogType.WARN, "H");
            Logger.sendMessage("err-msg", Logger.LogType.ERR, "H");
            Logger.sendMessage("crit-msg", Logger.LogType.CRIT, "H");
        } finally {
            jul.removeHandler(capture);
        }

        assertEquals(4, records.size());
        assertEquals(Level.INFO, records.get(0).getLevel());
        assertTrue(records.get(0).getMessage().contains("[H][INFO] info-msg"));
        assertEquals(Level.WARNING, records.get(1).getLevel());
        assertTrue(records.get(1).getMessage().contains("[H][WARN] warn-msg"));
        assertEquals(Level.SEVERE, records.get(2).getLevel());
        assertTrue(records.get(2).getMessage().contains("[H][ERR] err-msg"));
        assertEquals(Level.SEVERE, records.get(3).getLevel());
        assertTrue(records.get(3).getMessage().contains("[H][CRIT] crit-msg"));
    }
}

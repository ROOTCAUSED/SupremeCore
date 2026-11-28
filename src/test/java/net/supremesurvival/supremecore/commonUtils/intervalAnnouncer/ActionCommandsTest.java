package net.supremesurvival.supremecore.commonUtils.intervalAnnouncer;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ActionCommandsTest {

    @BeforeEach
    void setUp() {
        IntervalAnnouncer.announcements = new ArrayList<>();
        IntervalAnnouncer.disableSounds = true;
    }

    @AfterEach
    void tearDown() {
        IntervalAnnouncer.announcements = new ArrayList<>();
        IntervalAnnouncer.iTask = null;
    }

    @Test
    void stopCallsAnnouncerDisableOnly() {
        IntervalAnnouncer.iTask = mock(org.bukkit.scheduler.BukkitTask.class);
        IntervalAnnouncer announcer = mock(IntervalAnnouncer.class);
        ActionCommands commands = new ActionCommands(announcer);
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission("announcer.stop")).thenReturn(true);

        commands.onCommand(sender, mock(Command.class), "aa", new String[]{"stop"});

        verify(announcer).disable();
    }

    @Test
    void addJoinsMultiWordMessageCleanlyAndSaves() {
        IntervalAnnouncer announcer = mock(IntervalAnnouncer.class);
        ActionCommands commands = new ActionCommands(announcer);
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission("announcer.add")).thenReturn(true);

        commands.onCommand(sender, mock(Command.class), "aa", new String[]{"add", "Hello", "world", "from", "Towny"});

        assertEquals(1, IntervalAnnouncer.announcements.size());
        assertEquals("Hello world from Towny", IntervalAnnouncer.announcements.get(0));
        verify(announcer).saveAnnouncements();
    }

    @Test
    void deniesSubcommandWithoutPermission() {
        IntervalAnnouncer announcer = mock(IntervalAnnouncer.class);
        ActionCommands commands = new ActionCommands(announcer);
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission("announcer.add")).thenReturn(false);

        commands.onCommand(sender, mock(Command.class), "aa", new String[]{"add", "secret"});

        assertTrue(IntervalAnnouncer.announcements.isEmpty());
        verify(announcer, never()).saveAnnouncements();
    }
}

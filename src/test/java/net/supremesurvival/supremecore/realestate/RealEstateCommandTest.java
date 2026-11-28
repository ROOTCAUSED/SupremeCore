package net.supremesurvival.supremecore.realestate;

import net.supremesurvival.supremecore.SupremeCore;
import net.supremesurvival.supremecore.commonUtils.fileHandler.ConfigUtility;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RealEstateCommandTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        SupremeCore plugin = mock(SupremeCore.class);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getResource("RealEstate/config.yml"))
                .thenReturn(new ByteArrayInputStream("view:\n  cooldown-seconds: 30\n  world-allowlist: []\n".getBytes(StandardCharsets.UTF_8)));
        new ConfigUtility(plugin);
    }

    @AfterEach
    void tearDown() {
        new ConfigUtility(null);
        ConfigUtility.clearCache();
    }

    @Test
    void enforcesListAndViewPermissions() {
        RealEstateManager manager = mock(RealEstateManager.class);
        RealEstateCommand cmd = new RealEstateCommand(manager);
        Command bukkitCmd = mock(Command.class);

        Player player = mock(Player.class);
        when(player.hasPermission("realestate.list")).thenReturn(false);
        when(player.hasPermission("realestate.view")).thenReturn(false);

        cmd.onCommand(player, bukkitCmd, "re", new String[]{"list"});
        cmd.onCommand(player, bukkitCmd, "re", new String[]{"view", "1"});

        verify(manager, never()).getListings(any());
        verify(manager, never()).getListingById(anyInt());
        verify(player, times(2)).sendMessage(argThat((String s) -> s.toLowerCase().contains("permission")));
    }

    @Test
    void cooldownOnlyRecordedAfterSuccessfulTeleport() {
        RealEstateManager manager = mock(RealEstateManager.class);
        RealEstateListing listing = new RealEstateListing(1, "Riverton", "world", 8, 8, 100.0);
        when(manager.getListingById(1)).thenReturn(listing);

        Location loc = new Location(mock(World.class), 8.5, 65.0, 8.5);
        RealEstateCommand cmd = new RealEstateCommand(manager);
        Command bukkitCmd = mock(Command.class);

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.hasPermission("realestate.view")).thenReturn(true);
        when(player.hasPermission("realestate.bypasscooldown")).thenReturn(false);

        // 1. Unsafe / null target -> should NOT burn cooldown
        when(manager.resolveTeleportLocation(listing)).thenReturn(null);
        cmd.onCommand(player, bukkitCmd, "re", new String[]{"view", "1"});

        // 2. Cancelled teleport -> should NOT burn cooldown
        when(manager.resolveTeleportLocation(listing)).thenReturn(loc);
        when(player.teleport(loc)).thenReturn(false);
        cmd.onCommand(player, bukkitCmd, "re", new String[]{"view", "1"});

        // 3. Successful teleport -> succeeds (was not blocked by cooldown!) and records cooldown
        when(player.teleport(loc)).thenReturn(true);
        cmd.onCommand(player, bukkitCmd, "re", new String[]{"view", "1"});
        verify(player, times(2)).teleport(loc);

        // 4. Immediate retry -> blocked by cooldown (teleport still called only twice)
        cmd.onCommand(player, bukkitCmd, "re", new String[]{"view", "1"});
        verify(player, times(2)).teleport(loc);
        verify(player).sendMessage(argThat((String s) -> s.toLowerCase().contains("wait")));
    }
}

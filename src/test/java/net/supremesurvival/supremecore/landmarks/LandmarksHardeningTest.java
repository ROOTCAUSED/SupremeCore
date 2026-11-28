package net.supremesurvival.supremecore.landmarks;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LandmarksHardeningTest {

    @AfterEach
    void tearDown() {
        LandmarkManager.landmarkList.clear();
        PlayerListeners.landmarksDiscovered.clear();
        PlayerListeners.landmarksDiscoveredAt.clear();
        PlayerListeners.clearTracking();
    }

    @Test
    void symmetricEntryExitAndWorldCheckAndQuitCleanup() {
        ProtectedRegion region = mock(ProtectedRegion.class);
        when(region.getMinimumPoint()).thenReturn(BlockVector3.at(0, 64, 0));
        when(region.getMaximumPoint()).thenReturn(BlockVector3.at(10, 74, 10));
        when(region.contains(anyInt(), anyInt(), anyInt())).thenReturn(false);

        Landmark landmark = new Landmark(
                Landmark.LandmarkType.CAVE, region, "DeepFallows", "", "lm1", "Survival", 20
        );
        LandmarkManager.landmarkList.add(landmark);

        World survival = mock(World.class);
        when(survival.getName()).thenReturn("Survival");
        World nether = mock(World.class);
        when(nether.getName()).thenReturn("world_nether");

        PlayerListeners listeners = new PlayerListeners();

        // Point (12, 69, 5) is outside region (max 10) but within discoveryRadius 20 of center (5, 69, 5)
        Location inRadius1 = new Location(survival, 12, 69, 5);
        Location inRadius2 = new Location(survival, 13, 69, 5);
        Location otherWorld = new Location(nether, 12, 69, 5);

        assertTrue(listeners.isInside(landmark, inRadius1));
        assertFalse(listeners.isInside(landmark, otherWorld));

        Player player = mock(Player.class);
        UUID playerId = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getWorld()).thenReturn(survival);

        // Move 1: enters discovery radius
        listeners.onPlayerMove(new PlayerMoveEvent(player, new Location(survival, 50, 69, 5), inRadius1));
        assertTrue(PlayerListeners.isTrackedInLandmark(playerId));

        // Move 2: another step inside discovery radius -> must NOT emit "You have exited"
        listeners.onPlayerMove(new PlayerMoveEvent(player, inRadius1, inRadius2));
        assertTrue(PlayerListeners.isTrackedInLandmark(playerId));
        verify(player, never()).sendTitle(contains("exited"), anyString(), anyInt(), anyInt(), anyInt());

        // Move 3: same-coordinate cross-world move MUST clear landmark tracking and emit exit
        Location sameCoordsNether = new Location(nether, 13, 69, 5);
        listeners.onPlayerMove(new PlayerMoveEvent(player, inRadius2, sameCoordsNether));
        assertFalse(PlayerListeners.isTrackedInLandmark(playerId));
        verify(player, times(1)).sendTitle(contains("exited"), anyString(), anyInt(), anyInt(), anyInt());

        // Re-enter then quit cleans up tracking map
        listeners.onPlayerMove(new PlayerMoveEvent(player, new Location(survival, 50, 69, 5), inRadius1));
        assertTrue(PlayerListeners.isTrackedInLandmark(playerId));
        listeners.onPlayerQuit(new PlayerQuitEvent(player, ""));
        assertFalse(PlayerListeners.isTrackedInLandmark(playerId));
    }

    @Test
    void loadDataSkipsMalformedUuidLinesWithoutAborting(@TempDir Path tempDir) throws Exception {
        UUID u1 = UUID.randomUUID();
        UUID u2 = UUID.randomUUID();
        File data = tempDir.resolve("playerdata.txt").toFile();
        Files.writeString(data.toPath(),
                u1 + ":lm1@1000;\n" +
                "not-a-valid-uuid:lm2;\n" +
                u2 + ":lm3@2000;\n",
                StandardCharsets.UTF_8);

        LandmarkManager.loadData(data);

        assertTrue(PlayerListeners.landmarksDiscovered.containsKey(u1));
        assertTrue(PlayerListeners.landmarksDiscovered.containsKey(u2));
        assertEquals(2, PlayerListeners.landmarksDiscovered.size());
    }

    @Test
    void disableDoesNotThrowWhenDataFileUnset() {
        assertDoesNotThrow(LandmarkManager::disable);
    }

    @Test
    void landmarkCommandEnforcesNearestAndListPermissions() {
        LandmarkCommand cmd = new LandmarkCommand();
        Command bukkitCmd = mock(Command.class);
        Player player = mock(Player.class);
        when(player.hasPermission("landmarks.list")).thenReturn(false);
        when(player.hasPermission("landmarks.nearest")).thenReturn(false);

        cmd.onCommand(player, bukkitCmd, "landmarks", new String[]{"list"});
        cmd.onCommand(player, bukkitCmd, "landmarks", new String[]{"nearest"});

        verify(player, times(2)).sendMessage(argThat((String s) -> s.toLowerCase().contains("permission")));
    }
}

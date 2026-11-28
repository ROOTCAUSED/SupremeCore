package net.supremesurvival.supremecore.landmarks;

import net.citizensnpcs.api.CitizensAPI;
import net.supremesurvival.supremecore.commonUtils.TitleUtility;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;

import static net.supremesurvival.supremecore.landmarks.LandmarkManager.landmarkList;

public class PlayerListeners implements Listener {
    private static final HashMap<UUID, Landmark> playersInLandmarks = new HashMap<>();
    public static HashMap<UUID, List<String>> landmarksDiscovered = new HashMap<>();
    public static HashMap<UUID, Map<String, Long>> landmarksDiscoveredAt = new HashMap<>();

    @EventHandler
    public void join(PlayerJoinEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        landmarksDiscovered.putIfAbsent(id, new ArrayList<>());
        landmarksDiscoveredAt.putIfAbsent(id, new HashMap<>());
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;

        // Ignore movement-less events within the same world.
        if (Objects.equals(event.getFrom().getWorld(), event.getTo().getWorld())
                && event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        Player player = event.getPlayer();

        // Ignore NPCs if Citizens is present.
        if (Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("Citizens") && CitizensAPI.getNPCRegistry().isNPC(player)) {
            return;
        }

        Location to = event.getTo();

        Landmark current = playersInLandmarks.get(player.getUniqueId());
        if (current != null) {
            if (!isInside(current, to)) {
                TitleUtility.sendPlayer("You have exited " + current.getTitle(), "", 5, 20, 5, player);
                playersInLandmarks.remove(player.getUniqueId());
            } else {
                return;
            }
        }

        for (Landmark landmark : landmarkList) {
            if (isInside(landmark, to)) {
                if (!hasDiscovered(player, landmark.getID())) {
                    discoverLandmark(player, landmark);
                }
                playersInLandmarks.put(player.getUniqueId(), landmark);
                break;
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        playersInLandmarks.remove(event.getPlayer().getUniqueId());
    }

    static boolean isInside(Landmark landmark, Location loc) {
        return loc != null
                && loc.getWorld() != null
                && loc.getWorld().getName().equalsIgnoreCase(landmark.getWorldName())
                && landmark.isDiscoveredAt(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    static boolean isTrackedInLandmark(UUID playerId) {
        return playersInLandmarks.containsKey(playerId);
    }

    static void clearTracking() {
        playersInLandmarks.clear();
    }

    public void discoverLandmark(Player player, Landmark landmark) {
        UUID playerId = player.getUniqueId();
        List<String> landmarksPlayer = landmarksDiscovered.getOrDefault(playerId, new ArrayList<>());
        if (!landmarksPlayer.contains(landmark.getID())) {
            landmarksPlayer.add(landmark.getID());
            landmarksDiscovered.put(playerId, landmarksPlayer);

            Map<String, Long> discoveredAt = landmarksDiscoveredAt.getOrDefault(playerId, new HashMap<>());
            discoveredAt.put(landmark.getID(), System.currentTimeMillis());
            landmarksDiscoveredAt.put(playerId, discoveredAt);

            TitleUtility.sendPlayer("Landmark Discovered", landmark.getTitle(), 10, 40, 10, player);
            if (!landmark.getAnnouncement().isBlank()) {
                player.sendMessage(landmark.getAnnouncement());
            }
        }
    }

    public boolean hasDiscovered(Player player, String landmarkID) {
        List<String> discovered = landmarksDiscovered.get(player.getUniqueId());
        return discovered != null && discovered.contains(landmarkID);
    }
}

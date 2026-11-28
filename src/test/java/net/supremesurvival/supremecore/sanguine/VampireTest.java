package net.supremesurvival.supremecore.sanguine;

import net.supremesurvival.supremecore.SupremeCore;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VampireTest {

    @Test
    void fedVampireOnlyCancelsDirectSunlightCombustionNotBlockOrEntityFire() {
        Vampire vampire = new Vampire(mock(SupremeCore.class));
        UUID id = UUID.randomUUID();
        vampire.curse(id);
        vampire.markFed(id);

        World overworld = mock(World.class);
        when(overworld.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(overworld.getTime()).thenReturn(6000L);
        when(overworld.hasStorm()).thenReturn(false);
        Location loc = new Location(overworld, 10, 70, 10);
        Block skyBlock = mock(Block.class);
        when(skyBlock.getLightFromSky()).thenReturn((byte) 15);
        when(overworld.getBlockAt(10, 70, 10)).thenReturn(skyBlock);
        when(overworld.getBlockAt(loc)).thenReturn(skyBlock);
        when(overworld.getHighestBlockYAt(loc)).thenReturn(64);

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getWorld()).thenReturn(overworld);
        when(player.getLocation()).thenReturn(loc);

        // 1. Direct sunlight combustion IS cancelled
        EntityCombustEvent sunCombust = new EntityCombustEvent(player, 8);
        vampire.onCombust(sunCombust);
        assertTrue(sunCombust.isCancelled());

        // 2. Block-caused combustion (lava/fire/campfire) is NOT cancelled
        EntityCombustByBlockEvent blockCombust = new EntityCombustByBlockEvent(mock(Block.class), player, 8);
        vampire.onCombust(blockCombust);
        assertFalse(blockCombust.isCancelled());

        // 3. Entity-caused combustion (blaze/Fire Aspect) is NOT cancelled
        EntityCombustByEntityEvent entityCombust = new EntityCombustByEntityEvent(mock(Entity.class), player, 8);
        vampire.onCombust(entityCombust);
        assertFalse(entityCombust.isCancelled());
    }

    @Test
    void sunlightCheckReturnsFalseInNetherAndEnd() {
        Vampire vampire = new Vampire(mock(SupremeCore.class));

        World nether = mock(World.class);
        when(nether.getEnvironment()).thenReturn(World.Environment.NETHER);
        when(nether.getTime()).thenReturn(6000L);
        when(nether.hasStorm()).thenReturn(false);

        Player netherPlayer = mock(Player.class);
        when(netherPlayer.getWorld()).thenReturn(nether);
        when(netherPlayer.getLocation()).thenReturn(new Location(nether, 0, 70, 0));
        assertFalse(vampire.isInDirectSunlight(netherPlayer));

        World end = mock(World.class);
        when(end.getEnvironment()).thenReturn(World.Environment.THE_END);
        when(end.getTime()).thenReturn(6000L);
        when(end.hasStorm()).thenReturn(false);

        Player endPlayer = mock(Player.class);
        when(endPlayer.getWorld()).thenReturn(end);
        when(endPlayer.getLocation()).thenReturn(new Location(end, 0, 70, 0));
        assertFalse(vampire.isInDirectSunlight(endPlayer));
    }

    @Test
    void offHandInteractDoesNotTriggerFeeding() {
        Vampire vampire = new Vampire(mock(SupremeCore.class));
        UUID id = UUID.randomUUID();
        vampire.curse(id);

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        Villager villager = mock(Villager.class);
        when(villager.isSleeping()).thenReturn(true);

        PlayerInteractEntityEvent offHand = new PlayerInteractEntityEvent(player, villager, EquipmentSlot.OFF_HAND);
        vampire.onFeed(offHand);

        verify(player, never()).sendMessage(anyString());
    }

    @Test
    void disableBeforeEnableDoesNotThrow() {
        Vampire vampire = new Vampire(mock(SupremeCore.class));
        assertDoesNotThrow(vampire::disable);
    }
}

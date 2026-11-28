package net.supremesurvival.supremecore.loot;

import net.supremesurvival.supremecore.SupremeCore;
import net.supremesurvival.supremecore.artefacts.Artefact;
import net.supremesurvival.supremecore.artefacts.ArtefactManager;
import net.supremesurvival.supremecore.tomes.Tome;
import net.supremesurvival.supremecore.tomes.TomeManager;
import org.bukkit.NamespacedKey;
import org.bukkit.block.TileState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LootManagerTest {

    @AfterEach
    void tearDown() {
        TomeManager.tomes.clear();
        ArtefactManager.artefacts.clear();
    }

    @Test
    void eventHandlersNeverUseMonitorPriority() throws Exception {
        Method onGen = LootManager.class.getMethod("onLootGenerate", LootGenerateEvent.class);
        Method onOpen = LootManager.class.getMethod("onInventoryOpen", InventoryOpenEvent.class);

        EventHandler genAnn = onGen.getAnnotation(EventHandler.class);
        EventHandler openAnn = onOpen.getAnnotation(EventHandler.class);

        assertNotNull(genAnn);
        assertNotNull(openAnn);
        assertNotEquals(EventPriority.MONITOR, genAnn.priority());
        assertNotEquals(EventPriority.MONITOR, openAnn.priority());
    }

    @Test
    void zeroChanceNeverTriggersEvenWhenRandomReturnsZero() {
        Tome tome = mock(Tome.class);
        when(tome.getItem()).thenReturn(mock(ItemStack.class));
        TomeManager.tomes.add(tome);

        Artefact artefact = mock(Artefact.class);
        when(artefact.getItem()).thenReturn(mock(ItemStack.class));
        ArtefactManager.artefacts.add(artefact);

        Random zeroRandom = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };

        LootManager manager = new LootManager(mock(SupremeCore.class), NamespacedKey.minecraft("loot_injected"), zeroRandom);
        manager.configure(0.0, 0.0, 3, true);

        assertTrue(manager.rollRewards().isEmpty());
    }

    @Test
    void injectsOnceOnLootGenerateAndMarksPdc() {
        ItemStack tomeItem = mock(ItemStack.class);
        Tome tome = mock(Tome.class);
        when(tome.getItem()).thenReturn(tomeItem);
        TomeManager.tomes.add(tome);

        NamespacedKey key = NamespacedKey.minecraft("loot_injected");
        Random lowRandom = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };

        LootManager manager = new LootManager(mock(SupremeCore.class), key, lowRandom);
        manager.configure(1.0, 1.0, 1, true);

        TileState tile = mock(TileState.class, withSettings().extraInterfaces(InventoryHolder.class));
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(tile.getPersistentDataContainer()).thenReturn(pdc);
        when(pdc.get(key, PersistentDataType.BYTE)).thenReturn(null, (byte) 1);

        List<ItemStack> loot1 = new ArrayList<>();
        LootGenerateEvent event1 = mock(LootGenerateEvent.class);
        when(event1.getInventoryHolder()).thenReturn((InventoryHolder) tile);
        when(event1.getLoot()).thenReturn(loot1);

        manager.onLootGenerate(event1);
        assertEquals(1, loot1.size());
        assertSame(tomeItem, loot1.get(0));
        verify(pdc).set(key, PersistentDataType.BYTE, (byte) 1);
        verify(tile).update(false, false);

        // Second event on same already-marked chest does not double-inject
        List<ItemStack> loot2 = new ArrayList<>();
        LootGenerateEvent event2 = mock(LootGenerateEvent.class);
        when(event2.getInventoryHolder()).thenReturn((InventoryHolder) tile);
        when(event2.getLoot()).thenReturn(loot2);

        manager.onLootGenerate(event2);
        assertTrue(loot2.isEmpty());
    }

    @Test
    void injectsIntoMinecartChestPersistentDataHolder() {
        ItemStack tomeItem = mock(ItemStack.class);
        Tome tome = mock(Tome.class);
        when(tome.getItem()).thenReturn(tomeItem);
        TomeManager.tomes.add(tome);

        NamespacedKey key = NamespacedKey.minecraft("loot_injected");
        Random lowRandom = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };

        LootManager manager = new LootManager(mock(SupremeCore.class), key, lowRandom);
        manager.configure(1.0, 0.0, 1, true);

        org.bukkit.entity.minecart.StorageMinecart cart = mock(org.bukkit.entity.minecart.StorageMinecart.class);
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(cart.getPersistentDataContainer()).thenReturn(pdc);
        when(pdc.get(key, PersistentDataType.BYTE)).thenReturn(null, (byte) 1);

        List<ItemStack> loot = new ArrayList<>();
        LootGenerateEvent event = mock(LootGenerateEvent.class);
        when(event.getInventoryHolder()).thenReturn(cart);
        when(event.getLoot()).thenReturn(loot);

        manager.onLootGenerate(event);
        assertEquals(1, loot.size());
        verify(pdc).set(key, PersistentDataType.BYTE, (byte) 1);
    }
}

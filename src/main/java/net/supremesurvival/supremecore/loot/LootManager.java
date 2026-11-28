package net.supremesurvival.supremecore.loot;

import net.supremesurvival.supremecore.SupremeCore;
import net.supremesurvival.supremecore.artefacts.Artefact;
import net.supremesurvival.supremecore.artefacts.ArtefactManager;
import net.supremesurvival.supremecore.commonUtils.Logger;
import net.supremesurvival.supremecore.commonUtils.fileHandler.ConfigUtility;
import net.supremesurvival.supremecore.tomes.Tome;
import net.supremesurvival.supremecore.tomes.TomeManager;
import org.bukkit.NamespacedKey;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.TileState;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.Lootable;
import org.bukkit.event.world.LootGenerateEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LootManager implements Listener {
    private static final String HANDLE = "Loot";

    private final SupremeCore plugin;
    private final Random random;
    private final NamespacedKey injectedKey;

    private double tomeChance;
    private double artefactChance;
    private int maxRollsPerChest;
    private boolean requireLootTable;

    public LootManager(SupremeCore plugin) {
        this(plugin, new NamespacedKey(plugin, "loot_injected"), new Random());
    }

    LootManager(SupremeCore plugin, NamespacedKey injectedKey, Random random) {
        this.plugin = plugin;
        this.injectedKey = injectedKey;
        this.random = random;
    }

    public void enable() {
        FileConfiguration config = ConfigUtility.getModuleConfig("Loot");
        configure(
                config.getDouble("injection.tome-chance", 0.12),
                config.getDouble("injection.artefact-chance", 0.04),
                config.getInt("injection.max-rolls", 1),
                config.getBoolean("injection.require-loot-table", true));

        Logger.sendMessage("Loot module enabled. tomeChance=" + tomeChance + ", artefactChance=" + artefactChance,
                Logger.LogType.INFO, HANDLE);
    }

    void configure(double tomeChance, double artefactChance, int maxRollsPerChest, boolean requireLootTable) {
        this.tomeChance = clampChance(tomeChance);
        this.artefactChance = clampChance(artefactChance);
        this.maxRollsPerChest = Math.max(1, maxRollsPerChest);
        this.requireLootTable = requireLootTable;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLootGenerate(LootGenerateEvent event) {
        if (!requireLootTable) {
            // When require-loot-table is off, onInventoryOpen covers plain containers; the
            // loot-generate path still handles loot-table-generated ones (this event only
            // fires for those) and the injected flag keeps the two handlers exclusive.
            if (!(event.getInventoryHolder() instanceof Lootable lootable)
                    || lootable.getLootTable() == null) {
                return;
            }
        }

        InventoryHolder holder = event.getInventoryHolder();
        org.bukkit.persistence.PersistentDataHolder dataHolder = resolveDataHolder(holder);
        if (dataHolder == null) {
            return;
        }

        if (hasInjectedLoot(dataHolder)) {
            return;
        }

        List<ItemStack> rewards = rollRewards();
        if (!rewards.isEmpty()) {
            event.getLoot().addAll(rewards);
        }
        markInjected(holder);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (requireLootTable) {
            return;
        }

        if (!(event.getPlayer() instanceof Player)) {
            return;
        }

        InventoryHolder holder = event.getInventory().getHolder();
        org.bukkit.persistence.PersistentDataHolder dataHolder = resolveDataHolder(holder);
        if (dataHolder == null) {
            return;
        }

        if (hasInjectedLoot(dataHolder)) {
            return;
        }

        List<ItemStack> rewards = rollRewards();

        // Mark PDC before touching the inventory: markInjected flushes the block state,
        // and doing it after addItem would revert the container to its snapshot and
        // silently drop the injected items.
        markInjected(holder);
        Inventory inventory = event.getInventory();
        for (ItemStack reward : rewards) {
            inventory.addItem(reward);
        }
    }

    List<ItemStack> rollRewards() {
        List<ItemStack> rewards = new ArrayList<>();

        for (int roll = 0; roll < maxRollsPerChest; roll++) {
            if (tomeChance > 0.0 && random.nextDouble() < tomeChance) {
                Tome tome = randomTome();
                if (tome != null) {
                    rewards.add(tome.getItem());
                }
            } else if (artefactChance > 0.0 && random.nextDouble() < artefactChance) {
                Artefact artefact = randomArtefact();
                if (artefact != null) {
                    rewards.add(artefact.getItem());
                }
            }
        }

        return rewards;
    }

    private org.bukkit.persistence.PersistentDataHolder resolveDataHolder(InventoryHolder holder) {
        if (holder instanceof org.bukkit.persistence.PersistentDataHolder pdh) {
            return pdh;
        }
        if (holder instanceof DoubleChest doubleChest) {
            if (doubleChest.getLeftSide() instanceof org.bukkit.persistence.PersistentDataHolder left) {
                return left;
            }
            if (doubleChest.getRightSide() instanceof org.bukkit.persistence.PersistentDataHolder right) {
                return right;
            }
        }
        return null;
    }

    private boolean hasInjectedLoot(org.bukkit.persistence.PersistentDataHolder dataHolder) {
        if (dataHolder instanceof TileState tileState) {
            return new LootChest(tileState, injectedKey).hasInjectedLoot();
        }
        Byte value = dataHolder.getPersistentDataContainer().get(injectedKey, org.bukkit.persistence.PersistentDataType.BYTE);
        return value != null && value == (byte) 1;
    }

    private void markInjected(InventoryHolder holder) {
        if (holder instanceof DoubleChest doubleChest) {
            markSide(doubleChest.getLeftSide());
            markSide(doubleChest.getRightSide());
            return;
        }
        if (holder instanceof TileState tileState) {
            new LootChest(tileState, injectedKey).markInjected();
        } else if (holder instanceof org.bukkit.persistence.PersistentDataHolder pdh) {
            pdh.getPersistentDataContainer().set(injectedKey, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
        }
    }

    private void markSide(InventoryHolder side) {
        if (side instanceof TileState tileState) {
            new LootChest(tileState, injectedKey).markInjected();
        } else if (side instanceof org.bukkit.persistence.PersistentDataHolder pdh) {
            pdh.getPersistentDataContainer().set(injectedKey, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
        }
    }

    private Tome randomTome() {
        if (TomeManager.tomes.isEmpty()) {
            return null;
        }
        return TomeManager.tomes.get(random.nextInt(TomeManager.tomes.size()));
    }

    private Artefact randomArtefact() {
        if (ArtefactManager.artefacts.isEmpty()) {
            return null;
        }
        return ArtefactManager.artefacts.get(random.nextInt(ArtefactManager.artefacts.size()));
    }

    private double clampChance(double value) {
        if (value < 0.0) return 0.0;
        return Math.min(value, 1.0);
    }
}

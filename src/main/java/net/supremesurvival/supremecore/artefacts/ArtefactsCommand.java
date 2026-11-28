package net.supremesurvival.supremecore.artefacts;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class ArtefactsCommand implements CommandExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("/artefacts retrieve");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("retrieve")) {
            if (!player.hasPermission("artefacts.retrieve")) {
                player.sendMessage("You do not have permission to use this command.");
                return true;
            }

            int overflowCount = 0;
            for (Artefact artefact : ArtefactManager.artefacts) {
                Map<Integer, ItemStack> overflow = player.getInventory().addItem(artefact.getItem());
                for (ItemStack leftover : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                    overflowCount++;
                }
            }

            player.sendMessage("Retrieved " + ArtefactManager.artefacts.size() + " artefact(s).");
            if (overflowCount > 0) {
                player.sendMessage("Inventory full — dropped " + overflowCount + " artefact(s) at your feet.");
            }
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("add")) {
            if (!player.hasPermission("artefacts.add")) {
                player.sendMessage("You do not have permission to use this command.");
                return true;
            }

            ItemStack inHand = player.getInventory().getItemInMainHand();
            if (inHand.getType().isAir()) {
                player.sendMessage("Hold the item you want to add in your main hand.");
                return true;
            }

            player.sendMessage("Artefact add flow is not implemented yet. Configure artefacts in Artefacts/config.yml.");
            return true;
        }

        player.sendMessage("Usage: /artefacts retrieve");
        return true;
    }
}

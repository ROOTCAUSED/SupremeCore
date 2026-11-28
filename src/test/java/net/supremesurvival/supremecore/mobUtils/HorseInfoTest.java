package net.supremesurvival.supremecore.mobUtils;

import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HorseInfoTest {

    @Test
    void consoleSenderReceivesDirectReplyAndNullAttributesDoNotThrow() {
        HorseInfo cmd = new HorseInfo();
        Command bukkitCmd = mock(Command.class);

        CommandSender console = mock(CommandSender.class);
        assertTrue(cmd.onCommand(console, bukkitCmd, "horseinfo", new String[0]));
        verify(console).sendMessage(anyString());

        Horse horse = mock(Horse.class);
        when(horse.getName()).thenReturn("Roach");
        when(horse.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED)).thenReturn(null);
        when(horse.getAttribute(Attribute.GENERIC_MAX_HEALTH)).thenReturn(null);
        when(horse.getHealth()).thenReturn(20.0);
        when(horse.getJumpStrength()).thenReturn(0.7);
        when(horse.getOwner()).thenReturn(null);

        Player player = mock(Player.class);
        when(player.isInsideVehicle()).thenReturn(true);
        when(player.getVehicle()).thenReturn(horse);

        assertDoesNotThrow(() -> cmd.onCommand(player, bukkitCmd, "horseinfo", new String[0]));
        verify(player).sendMessage(argThat((String s) -> s.contains("Roach") && s.contains("Nobody")));
    }

    @Test
    void mobLootSkipsNullDropsSafely() {
        List<ItemStack> drops = new ArrayList<>();
        drops.add(null);
        EntityDeathEvent event = mock(EntityDeathEvent.class);
        when(event.getDrops()).thenReturn(drops);

        assertDoesNotThrow(() -> new MobLoot().checkLoot(event));
    }
}

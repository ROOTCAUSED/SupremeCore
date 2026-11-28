package net.supremesurvival.supremecore.morality;

import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MoralityHardeningTest {

    @Test
    void adjustMoralityDoesNotOverflowIntMax() {
        UUID id = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);

        Morality.adjustMorality(id, 100, "seed", false);
        Morality.adjustMorality(id, Integer.MAX_VALUE, "overflow-test", false);

        int after = Morality.getMorality(player);
        assertTrue(after > 0, "Morality should clamp to positive max, not wrap negative: " + after);
        assertEquals(16000, after);
    }

    @Test
    void selfKillDoesNotChangeMorality() {
        UUID id = UUID.randomUUID();
        Player self = mock(Player.class);
        when(self.getUniqueId()).thenReturn(id);
        when(self.getKiller()).thenReturn(self);

        Morality.adjustMorality(id, 500 - Morality.getMorality(self), "setup", false);
        int before = Morality.getMorality(self);

        PlayerDeathEvent event = mock(PlayerDeathEvent.class);
        when(event.getEntity()).thenReturn(self);

        new Morality().onPlayerKill(event);

        assertEquals(before, Morality.getMorality(self));
    }

    @Test
    void setMoralityDoesNotOverflowOnExtremeValues() {
        UUID id = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);

        Morality.setMorality(id, 16000, "seed", false);
        Morality.setMorality(id, Integer.MIN_VALUE, "min-set", false);
        assertEquals(-16000, Morality.getMorality(player));

        Morality.setMorality(id, Integer.MAX_VALUE, "max-set", false);
        assertEquals(16000, Morality.getMorality(player));
    }
}

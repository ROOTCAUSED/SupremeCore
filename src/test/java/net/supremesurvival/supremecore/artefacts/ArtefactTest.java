package net.supremesurvival.supremecore.artefacts;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArtefactTest {

    @Test
    void handlesNullNameAndNullLoreWithoutThrowing() {
        ItemStack stack = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(stack.getItemMeta()).thenReturn(meta);

        Artefact artefact = assertDoesNotThrow(() -> new Artefact(stack, null, null, "Common", 0));

        assertEquals("", artefact.getItemName());
        verify(meta).setDisplayName("");
        verify(stack).setItemMeta(meta);
    }
}

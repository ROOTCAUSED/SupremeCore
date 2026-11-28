package net.supremesurvival.supremecore.commonUtils;

import net.supremesurvival.supremecore.SupremeCore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ChatUtilTest {

    @Test
    void readsPlaceholderApiFlagDynamically() {
        SupremeCore plugin = mock(SupremeCore.class);
        plugin.placeholderAPI = false;
        ChatUtil chatUtil = new ChatUtil(plugin);

        assertFalse(chatUtil.isPlaceholderAPIEnabled());

        plugin.placeholderAPI = true;
        assertTrue(chatUtil.isPlaceholderAPIEnabled());
    }

    @Test
    void handlesNullInputsSafely() {
        ChatUtil chatUtil = new ChatUtil(null);
        assertFalse(chatUtil.isPlaceholderAPIEnabled());
        assertEquals("", chatUtil.formatCC(null));
        assertEquals("", chatUtil.setPlaceholders(null));
        assertEquals("plain", chatUtil.setPlaceholders("plain"));
    }
}

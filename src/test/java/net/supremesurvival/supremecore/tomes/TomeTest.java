package net.supremesurvival.supremecore.tomes;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TomeTest {

    @Test
    void unicodeTextDoesNotWipeBookPages() {
        String unicodeLore = "“The Fall of Riverton” — an ancient tale of café & résumé™.\nSecond paragraph with élan.";
        List<String> pages = Tome.getPages(unicodeLore);

        assertFalse(pages.isEmpty(), "Unicode characters must not cause lines.clear() book wipe");
        String combined = String.join("\n", pages);
        assertTrue(combined.contains("Riverton"));
        assertTrue(combined.contains("Second paragraph"));
    }
}

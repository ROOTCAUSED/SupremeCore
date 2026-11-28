package net.supremesurvival.supremecore.commonUtils.fileHandler;

import net.supremesurvival.supremecore.SupremeCore;
import org.bukkit.configuration.file.FileConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConfigUtilityTest {

    @AfterEach
    void tearDown() {
        new ConfigUtility(null);
        ConfigUtility.clearCache();
    }

    @Test
    void usesPluginDataFolderAndCopiesDefaultResource(@TempDir Path tempDir) {
        SupremeCore plugin = mock(SupremeCore.class);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getResource("Sample/config.yml"))
                .thenReturn(new ByteArrayInputStream("enabled: true\nvalue: 42\n".getBytes(StandardCharsets.UTF_8)));

        new ConfigUtility(plugin);

        File expected = new File(tempDir.toFile(), "Sample/config.yml");
        assertEquals(expected, ConfigUtility.getModuleConfigFile("Sample"));

        FileConfiguration cfg = ConfigUtility.getModuleConfig("Sample");
        assertTrue(expected.exists());
        assertTrue(cfg.getBoolean("enabled"));
        assertEquals(42, cfg.getInt("value"));
    }

    @Test
    void handlesMissingResourceWithoutNpe(@TempDir Path tempDir) {
        SupremeCore plugin = mock(SupremeCore.class);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getResource("Missing/config.yml")).thenReturn(null);

        new ConfigUtility(plugin);

        FileConfiguration cfg = assertDoesNotThrow(() -> ConfigUtility.getModuleConfig("Missing"));
        assertNotNull(cfg);
        assertTrue(ConfigUtility.getModuleConfigFile("Missing").exists());
    }

    @Test
    void cachesConfigUntilReloaded(@TempDir Path tempDir) throws Exception {
        SupremeCore plugin = mock(SupremeCore.class);
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getResource("Cached/config.yml"))
                .thenReturn(new ByteArrayInputStream("count: 1\n".getBytes(StandardCharsets.UTF_8)));

        new ConfigUtility(plugin);

        FileConfiguration first = ConfigUtility.getModuleConfig("Cached");
        assertEquals(1, first.getInt("count"));

        Files.writeString(ConfigUtility.getModuleConfigFile("Cached").toPath(), "count: 99\n", StandardCharsets.UTF_8);

        FileConfiguration cached = ConfigUtility.getModuleConfig("Cached");
        assertSame(first, cached);
        assertEquals(1, cached.getInt("count"));

        FileConfiguration reloaded = ConfigUtility.reloadModuleConfig("Cached");
        assertEquals(99, reloaded.getInt("count"));
    }
}

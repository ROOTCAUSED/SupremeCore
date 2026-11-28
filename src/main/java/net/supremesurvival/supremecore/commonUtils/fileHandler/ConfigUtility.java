package net.supremesurvival.supremecore.commonUtils.fileHandler;

import net.supremesurvival.supremecore.SupremeCore;
import net.supremesurvival.supremecore.commonUtils.Logger;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConfigUtility {
    static SupremeCore plugin;
    static String module;
    static ArrayList<String> moduleList = new ArrayList<>();
    private static final Map<String, FileConfiguration> moduleCache = new ConcurrentHashMap<>();

    final static String handle = "Config Utility";
    public ConfigUtility(SupremeCore plugin){
        ConfigUtility.plugin = plugin;
        moduleCache.clear();
    }
    private void loadCfg(){
        FileConfiguration config = ConfigUtility.plugin.getConfig();
        config.options().header("SupremeCore v" + ConfigUtility.plugin.getDescription().getVersion()+" Main configuration");
    }
    public void initCfg(){
        ConfigUtility.plugin.getConfig().options().copyDefaults(true);
        ConfigUtility.plugin.getServer().getConsoleSender().sendMessage(ChatColor.YELLOW + "[SupremeCore] [+] " + ChatColor.GRAY + "Config file loaded.");
        ConfigUtility.plugin.saveConfig();
    }

    public static File getModuleConfigFile(String module){
        if (plugin != null) {
            return new File(plugin.getDataFolder(), module + "/config.yml");
        }
        return new File("plugins/SupremeCore/" + module + "/config.yml");
    }

    public static void initModuleCfg(String module){
        ConfigUtility.module = module;
        File fileConfig = getModuleConfigFile(module);
        File parent = fileConfig.getParentFile();
        if (parent != null) parent.mkdirs();
        try{
            if(!fileConfig.exists()){
                InputStream inputStream = null;
                if (plugin != null) {
                    inputStream = plugin.getResource(module + "/config.yml");
                }
                if (inputStream != null) {
                    try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
                        FileConfiguration defaultCfg = YamlConfiguration.loadConfiguration(reader);
                        defaultCfg.save(fileConfig);
                    }
                    Logger.sendMessage("Created Config file for " + module, Logger.LogType.INFO, handle);
                } else {
                    Logger.sendMessage("Default resource " + module + "/config.yml not found; creating empty config.", Logger.LogType.WARN, handle);
                    new YamlConfiguration().save(fileConfig);
                }
            }
        }catch (IOException exception) {
            Logger.sendMessage("Cannot create config.yml for " + module + ": " + exception.getMessage(), Logger.LogType.ERR, handle);
        }
        if (!moduleList.contains(module)) {
            moduleList.add(module);
        }
    }

    public static void clearCache(){
        moduleCache.clear();
    }

    public static FileConfiguration reloadModuleConfig(String module){
        moduleCache.remove(module);
        initModuleCfg(module);
        FileConfiguration config = YamlConfiguration.loadConfiguration(getModuleConfigFile(module));
        moduleCache.put(module, config);
        return config;
    }

    public static FileConfiguration getModuleConfig(String module){
        FileConfiguration cached = moduleCache.get(module);
        if (cached != null) {
            return cached;
        }
        if(!isFile(module)){
            initModuleCfg(module);
        }
        File fileConfig = getModuleConfigFile(module);
        FileConfiguration ymlConfigFile = YamlConfiguration.loadConfiguration(fileConfig);
        moduleCache.put(module, ymlConfigFile);
        Logger.sendMessage("Retrieved config file for " + module, Logger.LogType.INFO, handle);
        return ymlConfigFile;
    }

    public static boolean isFile(String module)
    {
        return getModuleConfigFile(module).exists();
    }
}

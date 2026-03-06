package com.kohs.duels.config;

import com.kohs.duels.DuelsKoHsPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {

    private final DuelsKoHsPlugin plugin;

    // General
    private boolean enabled;

    // Request
    private int expireSeconds;
    private int cooldownSeconds;

    // Economy
    private boolean economyEnabled;
    private double losePercent;
    private String rounding;

    // Loot
    private boolean lootEnabled;
    private Material shulkerMaterial;
    private boolean dropMultipleShulkers;
    private int lootCooldownSeconds;

    // Teleport
    private int countdownSeconds;
    private boolean returnLoserToPrevious;
    private Location loserReturnLocation;
    private boolean loserReturnEnabled;

    // Command Block
    private boolean commandBlockEnabled;
    private List<String> blockedPrefixes;

    // Restrictions
    private boolean blockCreative;
    private boolean blockSpectator;

    // Arenas
    private String defaultArena;
    private Map<String, ArenaConfig> arenas;

    // Messages
    private String prefix;
    private Map<String, String> messages;

    public ConfigManager(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.arenas = new HashMap<>();
        this.messages = new HashMap<>();
        this.blockedPrefixes = new ArrayList<>();
        reload();
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();

        // General
        enabled = config.getBoolean("enabled", true);

        // Request
        expireSeconds = config.getInt("request.expireSeconds", 30);
        cooldownSeconds = config.getInt("request.cooldownSeconds", 10);

        // Economy
        economyEnabled = config.getBoolean("economy.enabled", true);
        losePercent = config.getDouble("economy.losePercent", 0.20);
        rounding = config.getString("economy.rounding", "FLOOR");

        // Loot
        lootEnabled = config.getBoolean("loot.enabled", true);
        String matName = config.getString("loot.shulkerMaterial", "BLACK_SHULKER_BOX");
        try {
            shulkerMaterial = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            shulkerMaterial = Material.BLACK_SHULKER_BOX;
        }
        dropMultipleShulkers = config.getBoolean("loot.dropMultipleShulkersIfNeeded", true);
        lootCooldownSeconds = config.getInt("loot.cooldownSeconds", 15);

        // Teleport
        countdownSeconds = config.getInt("teleport.countdownSeconds", 4);
        returnLoserToPrevious = config.getBoolean("teleport.returnLoserToPrevious", true);
        loserReturnEnabled = config.getBoolean("teleport.loserReturn.enabled", false);

        if (loserReturnEnabled) {
            String worldName = config.getString("teleport.loserReturn.world", "world");
            World world = Bukkit.getWorld(worldName);
            if (world != null) {
                double x = config.getDouble("teleport.loserReturn.x", 0);
                double y = config.getDouble("teleport.loserReturn.y", 100);
                double z = config.getDouble("teleport.loserReturn.z", 0);
                float yaw = (float) config.getDouble("teleport.loserReturn.yaw", 0);
                float pitch = (float) config.getDouble("teleport.loserReturn.pitch", 0);
                loserReturnLocation = new Location(world, x, y, z, yaw, pitch);
            }
        }

        // Command Block
        commandBlockEnabled = config.getBoolean("commandBlock.enabled", true);
        blockedPrefixes = config.getStringList("commandBlock.blockedPrefixes");
        if (blockedPrefixes.isEmpty()) {
            blockedPrefixes.add("/warp");
            blockedPrefixes.add("/shop");
            blockedPrefixes.add("/pv");
            blockedPrefixes.add("/spawn");
            blockedPrefixes.add("/home");
            blockedPrefixes.add("/tpa");
            blockedPrefixes.add("/tp");
        }

        // Restrictions
        blockCreative = config.getBoolean("restrictions.blockCreative", true);
        blockSpectator = config.getBoolean("restrictions.blockSpectator", true);

        // Arenas
        defaultArena = config.getString("arenas.defaultArena", "arena1");
        arenas.clear();

        ConfigurationSection arenasSection = config.getConfigurationSection("arenas.list");
        if (arenasSection != null) {
            for (String arenaName : arenasSection.getKeys(false)) {
                ConfigurationSection arenaSection = arenasSection.getConfigurationSection(arenaName);
                if (arenaSection != null) {
                    ArenaConfig arenaConfig = loadArena(arenaName, arenaSection);
                    if (arenaConfig != null) {
                        arenas.put(arenaName, arenaConfig);
                    }
                }
            }
        }

        // Messages
        prefix = config.getString("messages.prefix", "§8[§6KoHs§8] §r");
        messages.clear();

        ConfigurationSection messagesSection = config.getConfigurationSection("messages");
        if (messagesSection != null) {
            for (String key : messagesSection.getKeys(false)) {
                if (!key.equals("prefix")) {
                    messages.put(key, messagesSection.getString(key, ""));
                }
            }
        }
    }

    private ArenaConfig loadArena(String name, ConfigurationSection section) {
        boolean arenaEnabled = section.getBoolean("enabled", true);
        String worldName = section.getString("world", "world");
        World world = Bukkit.getWorld(worldName);

        if (world == null) {
            plugin.getLogger().warning("Arena '" + name + "': Mundo '" + worldName + "' no encontrado.");
            return null;
        }

        Location warningSpawn1 = loadLocation(world, section.getConfigurationSection("warningSpawn1"));
        Location warningSpawn2 = loadLocation(world, section.getConfigurationSection("warningSpawn2"));
        Location fightSpawn1 = loadLocation(world, section.getConfigurationSection("fightSpawn1"));
        Location fightSpawn2 = loadLocation(world, section.getConfigurationSection("fightSpawn2"));

        if (warningSpawn1 == null || warningSpawn2 == null || fightSpawn1 == null || fightSpawn2 == null) {
            plugin.getLogger().warning("Arena '" + name + "': Spawns incompletos.");
            return null;
        }

        return new ArenaConfig(name, arenaEnabled, world, warningSpawn1, warningSpawn2, fightSpawn1, fightSpawn2);
    }

    private Location loadLocation(World world, ConfigurationSection section) {
        if (section == null)
            return null;

        double x = section.getDouble("x", 0);
        double y = section.getDouble("y", 100);
        double z = section.getDouble("z", 0);
        float yaw = (float) section.getDouble("yaw", 0);
        float pitch = (float) section.getDouble("pitch", 0);

        return new Location(world, x, y, z, yaw, pitch);
    }

    public String getMessage(String key) {
        return prefix + messages.getOrDefault(key, "§cMensaje no encontrado: " + key);
    }

    public String getMessageRaw(String key) {
        return messages.getOrDefault(key, "§cMensaje no encontrado: " + key);
    }

    public String getPrefix() {
        return prefix;
    }

    // Getters
    public boolean isEnabled() {
        return enabled;
    }

    public int getExpireSeconds() {
        return expireSeconds;
    }

    public int getCooldownSeconds() {
        return cooldownSeconds;
    }

    public boolean isEconomyEnabled() {
        return economyEnabled;
    }

    public double getLosePercent() {
        return losePercent;
    }

    public String getRounding() {
        return rounding;
    }

    public boolean isLootEnabled() {
        return lootEnabled;
    }

    public Material getShulkerMaterial() {
        return shulkerMaterial;
    }

    public boolean isDropMultipleShulkers() {
        return dropMultipleShulkers;
    }

    public int getLootCooldownSeconds() {
        return lootCooldownSeconds;
    }

    public int getCountdownSeconds() {
        return countdownSeconds;
    }

    public boolean isReturnLoserToPrevious() {
        return returnLoserToPrevious;
    }

    public Location getLoserReturnLocation() {
        return loserReturnLocation;
    }

    public boolean isLoserReturnEnabled() {
        return loserReturnEnabled;
    }

    public boolean isCommandBlockEnabled() {
        return commandBlockEnabled;
    }

    public List<String> getBlockedPrefixes() {
        return blockedPrefixes;
    }

    public boolean isBlockCreative() {
        return blockCreative;
    }

    public boolean isBlockSpectator() {
        return blockSpectator;
    }

    public String getDefaultArena() {
        return defaultArena;
    }

    public Map<String, ArenaConfig> getArenas() {
        return arenas;
    }

    public ArenaConfig getAvailableArena() {
        // Primero intenta la arena por defecto
        ArenaConfig defaultArenaConfig = arenas.get(defaultArena);
        if (defaultArenaConfig != null && defaultArenaConfig.isEnabled()) {
            return defaultArenaConfig;
        }

        // Si no, busca cualquier arena habilitada
        for (ArenaConfig arena : arenas.values()) {
            if (arena.isEnabled()) {
                return arena;
            }
        }

        return null;
    }
}

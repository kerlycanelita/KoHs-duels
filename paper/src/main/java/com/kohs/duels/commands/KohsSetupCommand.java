package com.kohs.duels.commands;

import com.kohs.duels.DuelsKoHsPlugin;
import com.kohs.duels.config.ConfigManager;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class KohsSetupCommand implements CommandExecutor, TabCompleter {

    private final DuelsKoHsPlugin plugin;
    private final ConfigManager config;

    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "help", "arena", "reload", "save");

    private static final List<String> ARENA_ACTIONS = Arrays.asList(
            "create", "setworld", "setwarning1", "setwarning2",
            "setfight1", "setfight2", "enable", "disable", "default");

    public KohsSetupCommand(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {

        if (!sender.hasPermission("duelskohs.admin")) {
            sender.sendMessage(config.getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            showHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "help":
                showHelp(sender);
                break;

            case "arena":
                if (args.length < 2) {
                    sender.sendMessage("§cUso: /kohssetup arena <acción> [nombre]");
                    return true;
                }
                handleArena(sender, args);
                break;

            case "reload":
                plugin.reloadConfig();
                config.reload();
                sender.sendMessage(config.getMessage("config-reloaded"));
                break;

            case "save":
                try {
                    plugin.saveConfig();
                    sender.sendMessage(config.getMessage("config-saved"));
                } catch (Exception e) {
                    sender.sendMessage("§cError al guardar: " + e.getMessage());
                }
                break;

            default:
                sender.sendMessage("§cComando desconocido. Usa /kohssetup help");
                break;
        }

        return true;
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("§6§l=== KoHs Duels Setup ===");
        sender.sendMessage("§e/kohssetup help §7- Muestra esta ayuda");
        sender.sendMessage("§e/kohssetup arena create <nombre> §7- Crea una arena");
        sender.sendMessage("§e/kohssetup arena setworld <nombre> §7- Setea el mundo actual");
        sender.sendMessage("§e/kohssetup arena setwarning1 <nombre> §7- Guarda warningSpawn1");
        sender.sendMessage("§e/kohssetup arena setwarning2 <nombre> §7- Guarda warningSpawn2");
        sender.sendMessage("§e/kohssetup arena setfight1 <nombre> §7- Guarda fightSpawn1");
        sender.sendMessage("§e/kohssetup arena setfight2 <nombre> §7- Guarda fightSpawn2");
        sender.sendMessage("§e/kohssetup arena enable/disable <nombre> §7- Toggle arena");
        sender.sendMessage("§e/kohssetup arena default <nombre> §7- Arena por defecto");
        sender.sendMessage("§e/kohssetup reload §7- Recarga config");
        sender.sendMessage("§e/kohssetup save §7- Guarda config");
    }

    private void handleArena(CommandSender sender, String[] args) {
        if (args.length < 3 && !args[1].equalsIgnoreCase("list")) {
            sender.sendMessage("§cUso: /kohssetup arena <acción> <nombre>");
            return;
        }

        String action = args[1].toLowerCase();
        String arenaName = args.length >= 3 ? args[2] : "";

        FileConfiguration fileConfig = plugin.getConfig();
        String arenaPath = "arenas.list." + arenaName;

        switch (action) {
            case "create":
                if (fileConfig.contains(arenaPath)) {
                    sender.sendMessage("§cLa arena §e" + arenaName + " §cya existe.");
                    return;
                }

                // Crear arena con valores por defecto
                fileConfig.set(arenaPath + ".enabled", true);
                fileConfig.set(arenaPath + ".world", "world");
                fileConfig.set(arenaPath + ".warningSpawn1.x", 0.0);
                fileConfig.set(arenaPath + ".warningSpawn1.y", 100.0);
                fileConfig.set(arenaPath + ".warningSpawn1.z", 0.0);
                fileConfig.set(arenaPath + ".warningSpawn1.yaw", 0.0);
                fileConfig.set(arenaPath + ".warningSpawn1.pitch", 0.0);
                fileConfig.set(arenaPath + ".warningSpawn2.x", 10.0);
                fileConfig.set(arenaPath + ".warningSpawn2.y", 100.0);
                fileConfig.set(arenaPath + ".warningSpawn2.z", 0.0);
                fileConfig.set(arenaPath + ".warningSpawn2.yaw", 180.0);
                fileConfig.set(arenaPath + ".warningSpawn2.pitch", 0.0);
                fileConfig.set(arenaPath + ".fightSpawn1.x", 0.0);
                fileConfig.set(arenaPath + ".fightSpawn1.y", 80.0);
                fileConfig.set(arenaPath + ".fightSpawn1.z", 0.0);
                fileConfig.set(arenaPath + ".fightSpawn1.yaw", 0.0);
                fileConfig.set(arenaPath + ".fightSpawn1.pitch", 0.0);
                fileConfig.set(arenaPath + ".fightSpawn2.x", 10.0);
                fileConfig.set(arenaPath + ".fightSpawn2.y", 80.0);
                fileConfig.set(arenaPath + ".fightSpawn2.z", 0.0);
                fileConfig.set(arenaPath + ".fightSpawn2.yaw", 180.0);
                fileConfig.set(arenaPath + ".fightSpawn2.pitch", 0.0);

                plugin.saveConfig();
                config.reload();
                sender.sendMessage(config.getMessage("arena-created").replace("{arena}", arenaName));
                break;

            case "setworld":
                if (!validateArenaExists(sender, fileConfig, arenaPath, arenaName))
                    return;
                if (!requirePlayer(sender))
                    return;

                Player p = (Player) sender;
                fileConfig.set(arenaPath + ".world", p.getWorld().getName());
                plugin.saveConfig();
                config.reload();
                sender.sendMessage(config.getMessage("arena-updated")
                        .replace("{arena}", arenaName)
                        .replace("{field}", "world"));
                break;

            case "setwarning1":
                setLocationField(sender, fileConfig, arenaPath, arenaName, "warningSpawn1");
                break;

            case "setwarning2":
                setLocationField(sender, fileConfig, arenaPath, arenaName, "warningSpawn2");
                break;

            case "setfight1":
                setLocationField(sender, fileConfig, arenaPath, arenaName, "fightSpawn1");
                break;

            case "setfight2":
                setLocationField(sender, fileConfig, arenaPath, arenaName, "fightSpawn2");
                break;

            case "enable":
                if (!validateArenaExists(sender, fileConfig, arenaPath, arenaName))
                    return;
                fileConfig.set(arenaPath + ".enabled", true);
                plugin.saveConfig();
                config.reload();
                sender.sendMessage(config.getMessage("arena-enabled").replace("{arena}", arenaName));
                break;

            case "disable":
                if (!validateArenaExists(sender, fileConfig, arenaPath, arenaName))
                    return;
                fileConfig.set(arenaPath + ".enabled", false);
                plugin.saveConfig();
                config.reload();
                sender.sendMessage(config.getMessage("arena-disabled").replace("{arena}", arenaName));
                break;

            case "default":
                if (!validateArenaExists(sender, fileConfig, arenaPath, arenaName))
                    return;
                fileConfig.set("arenas.defaultArena", arenaName);
                plugin.saveConfig();
                config.reload();
                sender.sendMessage(config.getMessage("arena-default-set").replace("{arena}", arenaName));
                break;

            default:
                sender.sendMessage("§cAcción de arena desconocida: " + action);
                break;
        }
    }

    private void setLocationField(CommandSender sender, FileConfiguration fileConfig,
            String arenaPath, String arenaName, String fieldName) {
        if (!validateArenaExists(sender, fileConfig, arenaPath, arenaName))
            return;
        if (!requirePlayer(sender))
            return;

        Player p = (Player) sender;
        Location loc = p.getLocation();

        String path = arenaPath + "." + fieldName;
        fileConfig.set(path + ".x", loc.getX());
        fileConfig.set(path + ".y", loc.getY());
        fileConfig.set(path + ".z", loc.getZ());
        fileConfig.set(path + ".yaw", loc.getYaw());
        fileConfig.set(path + ".pitch", loc.getPitch());

        // También actualizar el mundo
        fileConfig.set(arenaPath + ".world", loc.getWorld().getName());

        plugin.saveConfig();
        config.reload();
        sender.sendMessage(config.getMessage("arena-updated")
                .replace("{arena}", arenaName)
                .replace("{field}", fieldName));
    }

    private boolean validateArenaExists(CommandSender sender, FileConfiguration fileConfig,
            String arenaPath, String arenaName) {
        if (!fileConfig.contains(arenaPath)) {
            sender.sendMessage(config.getMessage("arena-not-found").replace("{arena}", arenaName));
            return false;
        }
        return true;
    }

    private boolean requirePlayer(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cEste comando solo puede ser ejecutado por un jugador.");
            return false;
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("duelskohs.admin")) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("arena")) {
            return ARENA_ACTIONS.stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("arena")) {
            // Sugerir nombres de arenas existentes
            return config.getArenas().keySet().stream()
                    .filter(s -> s.startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return new ArrayList<>();
    }
}

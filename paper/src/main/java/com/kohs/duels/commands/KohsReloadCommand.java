package com.kohs.duels.commands;

import com.kohs.duels.DuelsKoHsPlugin;
import com.kohs.duels.config.ConfigManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class KohsReloadCommand implements CommandExecutor {

    private final DuelsKoHsPlugin plugin;
    private final ConfigManager config;

    public KohsReloadCommand(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {

        // Verificar permiso
        if (!sender.hasPermission("duelskohs.admin")) {
            sender.sendMessage(config.getMessage("no-permission"));
            return true;
        }

        // Recargar configuración
        plugin.reload();

        sender.sendMessage(config.getMessage("config-reloaded"));

        return true;
    }
}

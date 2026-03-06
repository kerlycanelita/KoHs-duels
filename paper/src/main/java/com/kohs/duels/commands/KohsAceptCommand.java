package com.kohs.duels.commands;

import com.kohs.duels.DuelsKoHsPlugin;
import com.kohs.duels.config.ConfigManager;
import com.kohs.duels.duel.DuelManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class KohsAceptCommand implements CommandExecutor, TabCompleter {

    private final DuelsKoHsPlugin plugin;
    private final ConfigManager config;
    private final DuelManager duelManager;

    public KohsAceptCommand(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
        this.duelManager = plugin.getDuelManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Este comando solo puede ser usado por jugadores.");
            return true;
        }

        // Verificar permiso
        if (!player.hasPermission("duelskohs.use")) {
            player.sendMessage(config.getMessage("no-permission"));
            return true;
        }

        // Verificar si el plugin está habilitado
        if (!config.isEnabled()) {
            player.sendMessage(config.getMessage("plugin-disabled"));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(config.getMessage("duel-not-found").replace("{player}", ""));
            return true;
        }

        String senderName = args[0];

        // Verificar si ya está en duelo
        if (duelManager.isInDuel(player.getUniqueId())) {
            player.sendMessage(config.getMessage("duel-in-duel"));
            return true;
        }

        // Aceptar solicitud
        duelManager.acceptRequest(player, senderName);

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String partial = args[0].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .filter(p -> !p.equals(sender))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(partial))
                    .collect(Collectors.toList());
        }

        return new ArrayList<>();
    }
}

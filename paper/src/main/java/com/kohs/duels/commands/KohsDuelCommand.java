package com.kohs.duels.commands;

import com.kohs.duels.DuelsKoHsPlugin;
import com.kohs.duels.config.ConfigManager;
import com.kohs.duels.duel.DuelManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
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

public class KohsDuelCommand implements CommandExecutor, TabCompleter {

    private final DuelsKoHsPlugin plugin;
    private final ConfigManager config;
    private final DuelManager duelManager;

    public KohsDuelCommand(DuelsKoHsPlugin plugin) {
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

        // Sin argumentos o help
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(player);
            return true;
        }

        String targetName = args[0];

        // Verificar auto-duelo
        if (targetName.equalsIgnoreCase(player.getName())) {
            player.sendMessage(config.getMessage("duel-self"));
            return true;
        }

        // Buscar jugador objetivo
        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            player.sendMessage(config.getMessage("player-not-found"));
            return true;
        }

        // Verificar modo de juego del sender
        if (config.isBlockCreative() && player.getGameMode() == GameMode.CREATIVE) {
            player.sendMessage(config.getMessage("duel-creative"));
            return true;
        }

        if (config.isBlockSpectator() && player.getGameMode() == GameMode.SPECTATOR) {
            player.sendMessage(config.getMessage("duel-spectator"));
            return true;
        }

        // Verificar modo de juego del target
        if (config.isBlockCreative() && target.getGameMode() == GameMode.CREATIVE) {
            player.sendMessage(config.getMessage("duel-creative"));
            return true;
        }

        if (config.isBlockSpectator() && target.getGameMode() == GameMode.SPECTATOR) {
            player.sendMessage(config.getMessage("duel-spectator"));
            return true;
        }

        // Verificar si alguno está en duelo
        if (duelManager.isInDuel(player.getUniqueId())) {
            player.sendMessage(config.getMessage("duel-in-duel"));
            return true;
        }

        if (duelManager.isInDuel(target.getUniqueId())) {
            player.sendMessage(config.getMessage("duel-target-in-duel")
                    .replace("{player}", target.getName()));
            return true;
        }

        // Enviar solicitud
        duelManager.sendRequest(player, target);

        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage(Component.text(""));
        player.sendMessage(Component.text("═══ ", NamedTextColor.GOLD)
                .append(Component.text("KoHs Duels", NamedTextColor.YELLOW))
                .append(Component.text(" ═══", NamedTextColor.GOLD)));
        player.sendMessage(Component.text(""));
        player.sendMessage(Component.text("/kohsduel <jugador>", NamedTextColor.YELLOW)
                .append(Component.text(" - Enviar solicitud de duelo", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/kohsacept <jugador>", NamedTextColor.YELLOW)
                .append(Component.text(" - Aceptar solicitud", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/kohsdeny <jugador>", NamedTextColor.YELLOW)
                .append(Component.text(" - Rechazar solicitud", NamedTextColor.GRAY)));
        player.sendMessage(Component.text(""));
        player.sendMessage(
                Component.text("⚔ Duelo por items: peleas con tu equipamiento actual.", NamedTextColor.GOLD));
        player.sendMessage(Component.text("⚠ El perdedor dropea su loot en shulkers.", NamedTextColor.RED));
        player.sendMessage(Component.text(""));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String partial = args[0].toLowerCase();
            List<String> completions = new ArrayList<>();
            completions.add("help");

            // Agregar nombres de jugadores online
            completions.addAll(Bukkit.getOnlinePlayers().stream()
                    .filter(p -> !p.equals(sender))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(partial))
                    .collect(Collectors.toList()));

            return completions;
        }

        return new ArrayList<>();
    }
}

package com.kohs.duels.listeners;

import com.kohs.duels.DuelsKoHsPlugin;
import com.kohs.duels.config.ConfigManager;
import com.kohs.duels.duel.DuelManager;
import com.kohs.duels.duel.DuelSession;
import com.kohs.duels.duel.DuelState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DuelListeners implements Listener {

    private final DuelsKoHsPlugin plugin;
    private final ConfigManager config;
    private final DuelManager duelManager;

    // Almacenar sesión para respawn handling
    private final Map<UUID, DuelSession> pendingRespawns = new HashMap<>();

    public DuelListeners(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
        this.duelManager = plugin.getDuelManager();
    }

    /**
     * Bloquear comandos durante duelo
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();

        // Bypass para admins
        if (player.hasPermission("duelskohs.admin")) {
            return;
        }

        if (!duelManager.isInDuel(player.getUniqueId())) {
            return;
        }

        if (!config.isCommandBlockEnabled()) {
            return;
        }

        String message = event.getMessage().toLowerCase();

        for (String prefix : config.getBlockedPrefixes()) {
            String lowerPrefix = prefix.toLowerCase();

            // Verificar si el comando empieza con el prefijo bloqueado
            if (message.startsWith(lowerPrefix) || message.startsWith(lowerPrefix.substring(1))) {
                event.setCancelled(true);
                player.sendMessage(config.getMessage("command-blocked"));
                return;
            }
        }
    }

    /**
     * Bloquear teleports externos durante duelo
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();

        // Bypass para admins
        if (player.hasPermission("duelskohs.admin")) {
            return;
        }

        if (!duelManager.isInDuel(player.getUniqueId())) {
            return;
        }

        // Verificar si el teleport fue permitido por el plugin
        if (duelManager.isTeleportAllowed(player.getUniqueId())) {
            return;
        }

        // Bloquear el teleport
        event.setCancelled(true);
        player.sendMessage(config.getMessage("teleport-blocked"));
    }

    /**
     * Manejar muerte en duelo
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();

        if (!duelManager.isInDuel(player.getUniqueId())) {
            return;
        }

        DuelSession session = duelManager.getSession(player.getUniqueId());
        if (session == null || session.getState() != DuelState.FIGHTING) {
            return;
        }

        // Obtener ganador
        UUID winnerUUID = session.getOpponent(player.getUniqueId());
        Player winner = Bukkit.getPlayer(winnerUUID);

        if (winner == null) {
            return;
        }

        // Guardar sesión para respawn
        pendingRespawns.put(player.getUniqueId(), session);

        // Limpiar drops normales (el loot se manejará en shulkers)
        event.getDrops().clear();
        event.setDroppedExp(0);

        // Finalizar duelo
        duelManager.endDuelByDeath(player, winner);
    }

    /**
     * Manejar respawn del perdedor
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        DuelSession session = pendingRespawns.remove(player.getUniqueId());

        if (session == null) {
            return;
        }

        // Programar teleport después del respawn
        duelManager.handleLoserRespawn(player, session);
    }

    /**
     * Manejar desconexión durante duelo (cuenta como pérdida)
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (!duelManager.isInDuel(player.getUniqueId())) {
            return;
        }

        // Verificar si es el ganador en fase de loot collection
        if (duelManager.isPendingWinnerReturn(player.getUniqueId())) {
            duelManager.processWinnerDisconnect(player);
            return;
        }

        DuelSession session = duelManager.getSession(player.getUniqueId());
        if (session == null) {
            return;
        }

        // Solo contar como pérdida si el duelo estaba activo
        if (session.getState() == DuelState.WARNING || session.getState() == DuelState.FIGHTING) {
            // Broadcast de quit
            Bukkit.broadcast(net.kyori.adventure.text.Component.text(
                    config.getMessage("duel-quit-lose").replace("{player}", player.getName())));

            duelManager.endDuelByQuit(player);
        }
    }

    /**
     * Manejar reconexión de jugador que salió durante duelo
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Verificar si este jugador tiene procesamiento pendiente
        if (duelManager.isPendingQuitLoser(player.getUniqueId())) {
            duelManager.processReconnectedLoser(player);
        }
    }
}

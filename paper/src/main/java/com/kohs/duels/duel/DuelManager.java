package com.kohs.duels.duel;

import com.kohs.duels.DuelsKoHsPlugin;
import com.kohs.duels.config.ArenaConfig;
import com.kohs.duels.config.ConfigManager;
import com.kohs.duels.loot.LootShulkerFactory;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DuelManager {

    private final DuelsKoHsPlugin plugin;
    private final ConfigManager config;

    // Solicitudes pendientes: target UUID -> request
    private final Map<UUID, DuelRequest> pendingRequests = new ConcurrentHashMap<>();

    // Cooldowns: player UUID -> timestamp cuando puede volver a enviar
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    // Duelos activos: player UUID -> session
    private final Map<UUID, DuelSession> activeDuels = new ConcurrentHashMap<>();

    // Teleports permitidos temporalmente: player UUID -> hasta cuando está
    // permitido
    private final Map<UUID, Long> allowedTeleports = new ConcurrentHashMap<>();

    // Jugadores que se desconectaron durante duelo y deben ser procesados al
    // reconectar
    private final Map<UUID, DuelSession> pendingQuitLosers = new ConcurrentHashMap<>();

    // Tasks de expiración
    private final Map<UUID, BukkitTask> expirationTasks = new ConcurrentHashMap<>();

    // Ganadores en fase de loot collection (15s)
    private final Map<UUID, DuelSession> pendingWinnerReturn = new ConcurrentHashMap<>();

    // Colores para fireworks
    private static final Color[] FIREWORK_COLORS = {
            Color.RED, Color.BLUE, Color.GREEN, Color.YELLOW, Color.PURPLE,
            Color.ORANGE, Color.LIME, Color.AQUA, Color.FUCHSIA
    };

    public DuelManager(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
    }

    /**
     * Envía una solicitud de duelo
     */
    public boolean sendRequest(Player sender, Player target) {
        UUID senderUUID = sender.getUniqueId();
        UUID targetUUID = target.getUniqueId();

        // Verificar cooldown
        if (isOnCooldown(senderUUID)) {
            long remaining = (cooldowns.get(senderUUID) - System.currentTimeMillis()) / 1000;
            sender.sendMessage(config.getMessage("duel-cooldown")
                    .replace("{seconds}", String.valueOf(remaining)));
            return false;
        }

        // Verificar si ya hay solicitud pendiente
        DuelRequest existingRequest = pendingRequests.get(targetUUID);
        if (existingRequest != null && existingRequest.getSender().equals(senderUUID) && !existingRequest.isExpired()) {
            sender.sendMessage(config.getMessage("duel-already-pending"));
            return false;
        }

        // Crear solicitud
        DuelRequest request = new DuelRequest(senderUUID, targetUUID, config.getExpireSeconds());
        pendingRequests.put(targetUUID, request);

        // Aplicar cooldown
        cooldowns.put(senderUUID, System.currentTimeMillis() + (config.getCooldownSeconds() * 1000L));

        // Notificar al sender
        sender.sendMessage(config.getMessage("duel-sent")
                .replace("{player}", target.getName())
                .replace("{seconds}", String.valueOf(config.getExpireSeconds())));

        // Notificar al target con botones interactivos
        sendInteractiveRequest(target, sender);

        // Programar expiración
        scheduleExpiration(request);

        return true;
    }

    private void sendInteractiveRequest(Player target, Player sender) {
        // Mensaje principal
        Component message = Component.text(config.getPrefix())
                .append(Component.text("⚔ ", NamedTextColor.GOLD))
                .append(Component.text(sender.getName(), NamedTextColor.YELLOW, TextDecoration.BOLD))
                .append(Component.text(" te envió un duelo KoHs (por items).", NamedTextColor.GREEN));

        // Botón Aceptar
        Component acceptButton = Component.text(" [✅ Aceptar] ", NamedTextColor.GREEN, TextDecoration.BOLD)
                .clickEvent(ClickEvent.runCommand("/kohsacept " + sender.getName()))
                .hoverEvent(HoverEvent.showText(Component.text("Click para aceptar el duelo", NamedTextColor.GREEN)));

        // Botón Rechazar
        Component denyButton = Component.text("[❌ Rechazar]", NamedTextColor.RED, TextDecoration.BOLD)
                .clickEvent(ClickEvent.runCommand("/kohsdeny " + sender.getName()))
                .hoverEvent(HoverEvent.showText(Component.text("Click para rechazar el duelo", NamedTextColor.RED)));

        target.sendMessage(message);
        target.sendMessage(
                Component.text("         ").append(acceptButton).append(Component.text(" ")).append(denyButton));
    }

    private void scheduleExpiration(DuelRequest request) {
        UUID targetUUID = request.getTarget();

        // Cancelar tarea anterior si existe
        BukkitTask oldTask = expirationTasks.remove(targetUUID);
        if (oldTask != null) {
            oldTask.cancel();
        }

        // Programar nueva expiración
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            DuelRequest current = pendingRequests.get(targetUUID);
            if (current != null && current.equals(request) && current.isExpired()) {
                pendingRequests.remove(targetUUID);
                expirationTasks.remove(targetUUID);

                // Notificar a ambos
                Player sender = Bukkit.getPlayer(request.getSender());
                Player target = Bukkit.getPlayer(request.getTarget());

                if (sender != null) {
                    Player targetPlayer = Bukkit.getPlayer(request.getTarget());
                    String targetName = targetPlayer != null ? targetPlayer.getName() : "Desconocido";
                    sender.sendMessage(config.getMessage("duel-expired").replace("{player}", targetName));
                }
                if (target != null) {
                    Player senderPlayer = Bukkit.getPlayer(request.getSender());
                    String senderName = senderPlayer != null ? senderPlayer.getName() : "Desconocido";
                    target.sendMessage(config.getMessage("duel-expired").replace("{player}", senderName));
                }
            }
        }, config.getExpireSeconds() * 20L);

        expirationTasks.put(targetUUID, task);
    }

    /**
     * Acepta una solicitud de duelo
     */
    public boolean acceptRequest(Player target, String senderName) {
        UUID targetUUID = target.getUniqueId();
        DuelRequest request = pendingRequests.get(targetUUID);

        if (request == null || request.isExpired()) {
            target.sendMessage(config.getMessage("duel-not-found").replace("{player}", senderName));
            return false;
        }

        Player sender = Bukkit.getPlayer(request.getSender());
        if (sender == null) {
            target.sendMessage(config.getMessage("player-not-found"));
            pendingRequests.remove(targetUUID);
            return false;
        }

        // Verificar que el nombre coincide
        if (!sender.getName().equalsIgnoreCase(senderName)) {
            target.sendMessage(config.getMessage("duel-not-found").replace("{player}", senderName));
            return false;
        }

        // Remover solicitud
        pendingRequests.remove(targetUUID);
        BukkitTask task = expirationTasks.remove(targetUUID);
        if (task != null)
            task.cancel();

        // Obtener arena disponible
        ArenaConfig arena = config.getAvailableArena();
        if (arena == null) {
            sender.sendMessage(config.getMessage("no-arenas"));
            target.sendMessage(config.getMessage("no-arenas"));
            return false;
        }

        // Crear sesión de duelo
        startDuel(sender, target, arena);

        return true;
    }

    /**
     * Rechaza una solicitud de duelo
     */
    public boolean denyRequest(Player target, String senderName) {
        UUID targetUUID = target.getUniqueId();
        DuelRequest request = pendingRequests.get(targetUUID);

        if (request == null) {
            target.sendMessage(config.getMessage("duel-not-found").replace("{player}", senderName));
            return false;
        }

        Player sender = Bukkit.getPlayer(request.getSender());

        // Verificar que el nombre coincide (si sender está online)
        if (sender != null && !sender.getName().equalsIgnoreCase(senderName)) {
            target.sendMessage(config.getMessage("duel-not-found").replace("{player}", senderName));
            return false;
        }

        // Remover solicitud
        pendingRequests.remove(targetUUID);
        BukkitTask task = expirationTasks.remove(targetUUID);
        if (task != null)
            task.cancel();

        // Notificar
        target.sendMessage(config.getMessage("duel-denied").replace("{player}", senderName));

        if (sender != null) {
            sender.sendMessage(config.getMessage("duel-denied-target").replace("{player}", target.getName()));
        }

        return true;
    }

    /**
     * Inicia un duelo
     */
    private void startDuel(Player player1, Player player2, ArenaConfig arena) {
        UUID uuid1 = player1.getUniqueId();
        UUID uuid2 = player2.getUniqueId();

        // Crear sesión
        DuelSession session = new DuelSession(uuid1, uuid2, arena);

        // Guardar ubicaciones previas
        session.setPlayer1PreviousLocation(player1.getLocation().clone());
        session.setPlayer2PreviousLocation(player2.getLocation().clone());

        // Registrar duelo activo
        activeDuels.put(uuid1, session);
        activeDuels.put(uuid2, session);

        // Teleport a warning spawns
        allowTeleportOnce(uuid1);
        allowTeleportOnce(uuid2);
        player1.teleport(arena.getWarningSpawn1());
        player2.teleport(arena.getWarningSpawn2());

        // Notificar
        String warningMsg = config.getMessage("duel-warning")
                .replace("{seconds}", String.valueOf(config.getCountdownSeconds()));
        player1.sendMessage(warningMsg);
        player2.sendMessage(warningMsg);

        // Title de advertencia
        Title warningTitle = Title.title(
                Component.text("⚠ DUELO KOHS", NamedTextColor.RED, TextDecoration.BOLD),
                Component.text("No puedes escapar", NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500)));
        player1.showTitle(warningTitle);
        player2.showTitle(warningTitle);

        // Programar inicio de pelea
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            startFight(session);
        }, config.getCountdownSeconds() * 20L);
    }

    private void startFight(DuelSession session) {
        // Verificar que ambos siguen conectados
        Player player1 = Bukkit.getPlayer(session.getPlayer1());
        Player player2 = Bukkit.getPlayer(session.getPlayer2());

        if (player1 == null || player2 == null) {
            // Alguien se desconectó durante el countdown
            return;
        }

        session.setState(DuelState.FIGHTING);

        // Teleport a fight spawns
        allowTeleportOnce(session.getPlayer1());
        allowTeleportOnce(session.getPlayer2());
        player1.teleport(session.getArena().getFightSpawn1());
        player2.teleport(session.getArena().getFightSpawn2());

        // Notificar
        player1.sendMessage(config.getMessage("duel-start"));
        player2.sendMessage(config.getMessage("duel-start"));

        // Title de inicio
        Title startTitle = Title.title(
                Component.text("¡PELEA!", NamedTextColor.GREEN, TextDecoration.BOLD),
                Component.text(""),
                Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(1), Duration.ofMillis(300)));
        player1.showTitle(startTitle);
        player2.showTitle(startTitle);
    }

    /**
     * Finaliza un duelo por muerte
     */
    public void endDuelByDeath(Player loser, Player winner) {
        DuelSession session = activeDuels.get(loser.getUniqueId());
        if (session == null)
            return;

        session.setState(DuelState.FINISHED);
        session.setWinner(winner.getUniqueId());
        session.setLoser(loser.getUniqueId());

        // Snapshot del inventario del perdedor
        session.snapshotLoserInventory(loser);

        finishDuel(session, winner, loser, loser.getLocation());
    }

    /**
     * Finaliza un duelo por desconexión
     */
    public void endDuelByQuit(Player quitter) {
        DuelSession session = activeDuels.get(quitter.getUniqueId());
        if (session == null)
            return;

        session.setState(DuelState.FINISHED);
        session.setLoser(quitter.getUniqueId());
        session.setWinner(session.getOpponent(quitter.getUniqueId()));

        // Snapshot del inventario antes de que se desconecte
        session.snapshotLoserInventory(quitter);

        Player winner = Bukkit.getPlayer(session.getWinner());

        // Marcar para procesar al reconectar
        pendingQuitLosers.put(quitter.getUniqueId(), session);

        // Limpiar inventario del quitter para evitar duplicación
        quitter.getInventory().clear();

        finishDuel(session, winner, null, winner != null ? winner.getLocation() : session.getArena().getFightSpawn1());
    }

    private void finishDuel(DuelSession session, Player winner, Player loser, Location lootDropLocation) {
        // Proteger contra doble finalización
        if (session.getState() == DuelState.ENDING || session.getState() == DuelState.FINISHED) {
            return;
        }

        session.setState(DuelState.ENDING);

        UUID winnerUUID = session.getWinner();
        UUID loserUUID = session.getLoser();

        // Obtener nombres
        String winnerName = winner != null ? winner.getName()
                : (Bukkit.getOfflinePlayer(winnerUUID).getName() != null ? Bukkit.getOfflinePlayer(winnerUUID).getName()
                        : "Desconocido");
        String loserName = loser != null ? loser.getName()
                : (Bukkit.getOfflinePlayer(loserUUID).getName() != null ? Bukkit.getOfflinePlayer(loserUUID).getName()
                        : "Desconocido");

        // Broadcast
        String broadcastMsg = config.getMessage("duel-win")
                .replace("{winner}", winnerName)
                .replace("{loser}", loserName);
        Bukkit.broadcast(Component.text(broadcastMsg));

        // Economía
        processEconomy(session, winner, loser);

        // Loot (shulkers)
        if (config.isLootEnabled()) {
            List<ItemStack> shulkers = LootShulkerFactory.createLootShulkers(
                    plugin,
                    session.getLoserInventorySnapshot(),
                    session.getLoserArmorSnapshot(),
                    session.getLoserOffhandSnapshot(),
                    loserName);

            for (ItemStack shulker : shulkers) {
                lootDropLocation.getWorld().dropItemNaturally(lootDropLocation, shulker);
            }
        }

        // === VICTORY CELEBRATION ===
        if (winner != null) {
            // Title de victoria
            Title victoryTitle = Title.title(
                    Component.text("GANASTE", NamedTextColor.GREEN, TextDecoration.BOLD),
                    Component.text("KoHs Duel", NamedTextColor.GRAY),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofMillis(500)));
            winner.showTitle(victoryTitle);

            // Sonido de victoria (XP level up)
            winner.playSound(winner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

            // Fireworks de victoria (2-3)
            spawnVictoryFireworks(winner.getLocation(), 2 + new Random().nextInt(2));

            // Mensaje de loot collecting
            int cooldownSeconds = config.getLootCooldownSeconds();
            winner.sendMessage(config.getMessage("loot-collecting")
                    .replace("{seconds}", String.valueOf(cooldownSeconds)));

            // Mantener al ganador en la arena durante el cooldown
            pendingWinnerReturn.put(winnerUUID, session);

            // Programar teleport después del cooldown de loot
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                returnWinnerToLocation(winnerUUID, session);
            }, cooldownSeconds * 20L);
        } else {
            // Remover duelos activos inmediatamente si no hay ganador online
            activeDuels.remove(session.getPlayer1());
            activeDuels.remove(session.getPlayer2());
            session.setState(DuelState.FINISHED);
        }
    }

    /**
     * Retorna al ganador a su ubicación previa después del cooldown de loot
     */
    private void returnWinnerToLocation(UUID winnerUUID, DuelSession session) {
        // Verificar que el ganador sigue pendiente (no se desconectó)
        if (!pendingWinnerReturn.containsKey(winnerUUID)) {
            return;
        }

        pendingWinnerReturn.remove(winnerUUID);

        // Remover duelos activos
        activeDuels.remove(session.getPlayer1());
        activeDuels.remove(session.getPlayer2());

        session.setState(DuelState.FINISHED);

        Player winner = Bukkit.getPlayer(winnerUUID);
        if (winner != null) {
            Location prevLoc = session.getPreviousLocation(winnerUUID);
            if (prevLoc != null) {
                allowTeleportOnce(winnerUUID);
                winner.teleport(prevLoc);
                winner.sendMessage(config.getMessage("returned-location"));
            }
        }
    }

    /**
     * Spawna fireworks de victoria alrededor del jugador
     */
    private void spawnVictoryFireworks(Location center, int count) {
        Random random = new Random();

        for (int i = 0; i < count; i++) {
            // Offset aleatorio cerca del jugador
            double offsetX = (random.nextDouble() - 0.5) * 4;
            double offsetZ = (random.nextDouble() - 0.5) * 4;
            Location fireworkLoc = center.clone().add(offsetX, 0, offsetZ);

            Firework firework = (Firework) center.getWorld().spawnEntity(fireworkLoc, EntityType.FIREWORK_ROCKET);
            FireworkMeta meta = firework.getFireworkMeta();

            // Colores aleatorios
            Color color1 = FIREWORK_COLORS[random.nextInt(FIREWORK_COLORS.length)];
            Color color2 = FIREWORK_COLORS[random.nextInt(FIREWORK_COLORS.length)];

            FireworkEffect effect = FireworkEffect.builder()
                    .withColor(color1, color2)
                    .withFade(Color.WHITE)
                    .with(FireworkEffect.Type.BALL_LARGE)
                    .trail(true)
                    .flicker(true)
                    .build();

            meta.addEffect(effect);
            meta.setPower(1);
            firework.setFireworkMeta(meta);

            // Hacer que el firework no haga daño
            firework.setShooter(null);
        }
    }

    private void processEconomy(DuelSession session, Player winner, Player loser) {
        if (!config.isEconomyEnabled() || !plugin.getVaultHook().isEnabled()) {
            return;
        }

        UUID loserUUID = session.getLoser();
        double balance = plugin.getVaultHook().getBalance(loserUUID);

        if (balance <= 0)
            return;

        double lossAmount = balance * config.getLosePercent();

        // Aplicar redondeo
        if (config.getRounding().equalsIgnoreCase("FLOOR")) {
            lossAmount = Math.floor(lossAmount);
        } else if (config.getRounding().equalsIgnoreCase("CEIL")) {
            lossAmount = Math.ceil(lossAmount);
        }

        if (lossAmount <= 0)
            return;

        // Quitar dinero al perdedor
        plugin.getVaultHook().withdraw(loserUUID, lossAmount);

        String percentStr = String.valueOf((int) (config.getLosePercent() * 100));
        String amountStr = String.format("%.2f", lossAmount);

        // Notificar
        if (loser != null) {
            loser.sendMessage(config.getMessage("duel-lose-money")
                    .replace("{amount}", amountStr)
                    .replace("{percent}", percentStr));
        }

        if (winner != null) {
            winner.sendMessage(config.getMessage("duel-win-money")
                    .replace("{amount}", amountStr)
                    .replace("{percent}", percentStr));
        }
    }

    /**
     * Procesa a un jugador que se reconecta después de salir durante un duelo
     */
    public void processReconnectedLoser(Player player) {
        DuelSession session = pendingQuitLosers.remove(player.getUniqueId());
        if (session == null)
            return;

        // Teleport a ubicación previa o loserReturn
        Location destination;
        if (config.isReturnLoserToPrevious()) {
            destination = session.getPreviousLocation(player.getUniqueId());
        } else if (config.isLoserReturnEnabled() && config.getLoserReturnLocation() != null) {
            destination = config.getLoserReturnLocation();
        } else {
            destination = session.getPreviousLocation(player.getUniqueId());
        }

        if (destination != null) {
            allowTeleportOnce(player.getUniqueId());
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                player.teleport(destination);
            }, 1L);
        }
    }

    /**
     * Maneja el respawn de un jugador que murió en duelo
     */
    public void handleLoserRespawn(Player player, DuelSession session) {
        Location destination;
        if (config.isReturnLoserToPrevious()) {
            destination = session.getPreviousLocation(player.getUniqueId());
        } else if (config.isLoserReturnEnabled() && config.getLoserReturnLocation() != null) {
            destination = config.getLoserReturnLocation();
        } else {
            destination = session.getPreviousLocation(player.getUniqueId());
        }

        if (destination != null) {
            allowTeleportOnce(player.getUniqueId());
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                player.teleport(destination);
            }, 1L);
        }
    }

    // === Helpers ===

    public void allowTeleportOnce(UUID player) {
        allowedTeleports.put(player, System.currentTimeMillis() + 5000L); // 5 segundos de gracia
    }

    public boolean isTeleportAllowed(UUID player) {
        Long until = allowedTeleports.get(player);
        if (until != null && System.currentTimeMillis() < until) {
            allowedTeleports.remove(player);
            return true;
        }
        return false;
    }

    public boolean isInDuel(UUID player) {
        return activeDuels.containsKey(player) || pendingWinnerReturn.containsKey(player);
    }

    public boolean isPendingWinnerReturn(UUID player) {
        return pendingWinnerReturn.containsKey(player);
    }

    /**
     * Maneja la desconexión del ganador durante la fase de loot collection
     */
    public void processWinnerDisconnect(Player player) {
        DuelSession session = pendingWinnerReturn.remove(player.getUniqueId());
        if (session == null)
            return;

        // Finalizar la sesión completamente
        activeDuels.remove(session.getPlayer1());
        activeDuels.remove(session.getPlayer2());
        session.setState(DuelState.FINISHED);
    }

    /**
     * Maneja la reconexión del ganador que se desconectó durante loot collection
     */
    public void processWinnerReconnect(Player player) {
        // Si se desconectó durante loot, simplemente teleportarlo a su ubicación previa
        // (la sesión ya fue removida en processWinnerDisconnect)
    }

    public DuelSession getSession(UUID player) {
        return activeDuels.get(player);
    }

    public boolean hasPendingRequest(UUID player) {
        return pendingRequests.containsKey(player);
    }

    public boolean isOnCooldown(UUID player) {
        Long until = cooldowns.get(player);
        return until != null && System.currentTimeMillis() < until;
    }

    public boolean isPendingQuitLoser(UUID player) {
        return pendingQuitLosers.containsKey(player);
    }

    public void cleanupAll() {
        // Devolver a todos los jugadores a sus ubicaciones previas
        for (Map.Entry<UUID, DuelSession> entry : activeDuels.entrySet()) {
            UUID playerUUID = entry.getKey();
            DuelSession session = entry.getValue();

            Player player = Bukkit.getPlayer(playerUUID);
            if (player != null) {
                Location prevLoc = session.getPreviousLocation(playerUUID);
                if (prevLoc != null) {
                    player.teleport(prevLoc);
                }
            }
        }

        // Devolver ganadores pendientes
        for (Map.Entry<UUID, DuelSession> entry : pendingWinnerReturn.entrySet()) {
            UUID playerUUID = entry.getKey();
            DuelSession session = entry.getValue();

            Player player = Bukkit.getPlayer(playerUUID);
            if (player != null) {
                Location prevLoc = session.getPreviousLocation(playerUUID);
                if (prevLoc != null) {
                    player.teleport(prevLoc);
                }
            }
        }

        activeDuels.clear();
        pendingRequests.clear();
        cooldowns.clear();
        allowedTeleports.clear();
        pendingQuitLosers.clear();
        pendingWinnerReturn.clear();

        for (BukkitTask task : expirationTasks.values()) {
            task.cancel();
        }
        expirationTasks.clear();
    }
}

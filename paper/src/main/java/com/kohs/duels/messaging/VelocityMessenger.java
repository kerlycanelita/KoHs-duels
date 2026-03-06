package com.kohs.duels.messaging;

import com.kohs.duels.DuelsKoHsPlugin;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Clase opcional para enviar broadcasts a Velocity
 * Solo funciona si el servidor está detrás de un proxy Velocity con el plugin
 * de Velocity instalado
 */
public class VelocityMessenger {

    private static final String CHANNEL = "duelskohs:broadcast";
    private final DuelsKoHsPlugin plugin;
    private boolean registered = false;

    public VelocityMessenger(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        try {
            Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
            registered = true;
            plugin.getLogger().info("Canal de mensajería Velocity registrado");
        } catch (Exception e) {
            plugin.getLogger().warning("No se pudo registrar canal Velocity: " + e.getMessage());
            registered = false;
        }
    }

    public void unregister() {
        if (registered) {
            try {
                Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, CHANNEL);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Envía un broadcast de duelo a través de Velocity
     */
    public void sendDuelBroadcast(String message) {
        if (!registered)
            return;

        // Necesitamos al menos un jugador conectado para enviar el mensaje
        Player player = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
        if (player == null)
            return;

        try {
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("DUEL_BROADCAST");
            out.writeUTF(message);

            player.sendPluginMessage(plugin, CHANNEL, out.toByteArray());
        } catch (Exception e) {
            plugin.getLogger().warning("Error enviando broadcast a Velocity: " + e.getMessage());
        }
    }
}

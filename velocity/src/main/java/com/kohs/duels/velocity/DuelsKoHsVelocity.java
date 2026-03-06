package com.kohs.duels.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

@Plugin(id = "duelskohs", name = "DuelsKoHs", version = "1.0.0", description = "Cross-server broadcast for KoHs Duels", authors = {
        "KoHs" })
public class DuelsKoHsVelocity {

    private final ProxyServer server;
    private final Logger logger;

    public static final ChannelIdentifier CHANNEL = MinecraftChannelIdentifier.from("duelskohs:broadcast");

    @Inject
    public DuelsKoHsVelocity(ProxyServer server, Logger logger) {
        this.server = server;
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        server.getChannelRegistrar().register(CHANNEL);
        logger.info("DuelsKoHs Velocity - Canal de broadcast registrado");
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getIdentifier().equals(CHANNEL)) {
            return;
        }

        // Marcar como manejado para que no se reenvíe automáticamente
        event.setResult(PluginMessageEvent.ForwardResult.handled());

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String subchannel = in.readUTF();

            if (subchannel.equals("DUEL_BROADCAST")) {
                String message = in.readUTF();

                // Broadcast a todos los jugadores en todos los servidores
                Component component = LegacyComponentSerializer.legacySection().deserialize(message);
                server.getAllPlayers().forEach(player -> player.sendMessage(component));

                logger.info("Broadcast de duelo: " + message);
            }

        } catch (IOException e) {
            logger.error("Error procesando mensaje de plugin", e);
        }
    }
}

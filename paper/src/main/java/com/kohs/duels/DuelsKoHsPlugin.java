package com.kohs.duels;

import com.kohs.duels.commands.KohsAceptCommand;
import com.kohs.duels.commands.KohsDenyCommand;
import com.kohs.duels.commands.KohsDuelCommand;
import com.kohs.duels.commands.KohsReloadCommand;
import com.kohs.duels.commands.KohsSetupCommand;
import com.kohs.duels.config.ConfigManager;
import com.kohs.duels.duel.DuelManager;
import com.kohs.duels.economy.VaultHook;
import com.kohs.duels.listeners.DuelListeners;
import com.kohs.duels.messaging.VelocityMessenger;
import org.bukkit.plugin.java.JavaPlugin;

public class DuelsKoHsPlugin extends JavaPlugin {

    private static DuelsKoHsPlugin instance;
    private ConfigManager configManager;
    private DuelManager duelManager;
    private VaultHook vaultHook;
    private VelocityMessenger velocityMessenger;

    @Override
    public void onEnable() {
        instance = this;

        // Guardar config por defecto
        saveDefaultConfig();

        // Inicializar managers
        this.configManager = new ConfigManager(this);
        this.duelManager = new DuelManager(this);

        // Inicializar Vault (opcional)
        this.vaultHook = new VaultHook(this);
        if (vaultHook.setupEconomy()) {
            getLogger().info("Vault detectado - Economía habilitada");
        } else {
            getLogger().info("Vault no encontrado - Economía deshabilitada");
        }

        // Registrar comandos
        getCommand("kohsduel").setExecutor(new KohsDuelCommand(this));
        getCommand("kohsacept").setExecutor(new KohsAceptCommand(this));
        getCommand("kohsdeny").setExecutor(new KohsDenyCommand(this));
        getCommand("kohsreload").setExecutor(new KohsReloadCommand(this));

        KohsSetupCommand setupCommand = new KohsSetupCommand(this);
        getCommand("kohssetup").setExecutor(setupCommand);
        getCommand("kohssetup").setTabCompleter(setupCommand);

        // Registrar listeners
        getServer().getPluginManager().registerEvents(new DuelListeners(this), this);

        // Inicializar mensajería Velocity (opcional)
        this.velocityMessenger = new VelocityMessenger(this);
        velocityMessenger.register();

        getLogger().info("DuelsKoHs habilitado correctamente!");
    }

    @Override
    public void onDisable() {
        // Limpiar duelos activos
        if (duelManager != null) {
            duelManager.cleanupAll();
        }

        // Desregistrar canal Velocity
        if (velocityMessenger != null) {
            velocityMessenger.unregister();
        }

        getLogger().info("DuelsKoHs deshabilitado.");
    }

    public static DuelsKoHsPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DuelManager getDuelManager() {
        return duelManager;
    }

    public VaultHook getVaultHook() {
        return vaultHook;
    }

    public VelocityMessenger getVelocityMessenger() {
        return velocityMessenger;
    }

    public void reload() {
        reloadConfig();
        configManager.reload();
    }
}

package com.kohs.duels.economy;

import com.kohs.duels.DuelsKoHsPlugin;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.UUID;

public class VaultHook {

    private final DuelsKoHsPlugin plugin;
    private Economy economy;
    private boolean enabled;

    public VaultHook(DuelsKoHsPlugin plugin) {
        this.plugin = plugin;
        this.enabled = false;
    }

    public boolean setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            return false;
        }

        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }

        economy = rsp.getProvider();
        enabled = economy != null;
        return enabled;
    }

    public boolean isEnabled() {
        return enabled && economy != null;
    }

    public double getBalance(UUID player) {
        if (!isEnabled())
            return 0;

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(player);
        return economy.getBalance(offlinePlayer);
    }

    public boolean withdraw(UUID player, double amount) {
        if (!isEnabled())
            return false;

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(player);
        return economy.withdrawPlayer(offlinePlayer, amount).transactionSuccess();
    }

    public boolean deposit(UUID player, double amount) {
        if (!isEnabled())
            return false;

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(player);
        return economy.depositPlayer(offlinePlayer, amount).transactionSuccess();
    }
}

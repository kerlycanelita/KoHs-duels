package com.kohs.duels.duel;

import com.kohs.duels.config.ArenaConfig;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class DuelSession {

    private final UUID player1;
    private final UUID player2;
    private final ArenaConfig arena;
    private final long startTime;

    private DuelState state;
    private Location player1PreviousLocation;
    private Location player2PreviousLocation;

    // Snapshot del inventario del perdedor (para shulker)
    private ItemStack[] loserInventorySnapshot;
    private ItemStack[] loserArmorSnapshot;
    private ItemStack[] loserOffhandSnapshot;

    private UUID winner;
    private UUID loser;

    public DuelSession(UUID player1, UUID player2, ArenaConfig arena) {
        this.player1 = player1;
        this.player2 = player2;
        this.arena = arena;
        this.startTime = System.currentTimeMillis();
        this.state = DuelState.WARNING;
    }

    public UUID getPlayer1() {
        return player1;
    }

    public UUID getPlayer2() {
        return player2;
    }

    public ArenaConfig getArena() {
        return arena;
    }

    public long getStartTime() {
        return startTime;
    }

    public DuelState getState() {
        return state;
    }

    public void setState(DuelState state) {
        this.state = state;
    }

    public Location getPlayer1PreviousLocation() {
        return player1PreviousLocation;
    }

    public void setPlayer1PreviousLocation(Location loc) {
        this.player1PreviousLocation = loc;
    }

    public Location getPlayer2PreviousLocation() {
        return player2PreviousLocation;
    }

    public void setPlayer2PreviousLocation(Location loc) {
        this.player2PreviousLocation = loc;
    }

    public UUID getOpponent(UUID player) {
        if (player.equals(player1))
            return player2;
        if (player.equals(player2))
            return player1;
        return null;
    }

    public Location getPreviousLocation(UUID player) {
        if (player.equals(player1))
            return player1PreviousLocation;
        if (player.equals(player2))
            return player2PreviousLocation;
        return null;
    }

    public void setPreviousLocation(UUID player, Location loc) {
        if (player.equals(player1)) {
            player1PreviousLocation = loc;
        } else if (player.equals(player2)) {
            player2PreviousLocation = loc;
        }
    }

    public boolean isParticipant(UUID player) {
        return player.equals(player1) || player.equals(player2);
    }

    public void snapshotLoserInventory(Player loser) {
        this.loserInventorySnapshot = loser.getInventory().getContents().clone();
        this.loserArmorSnapshot = loser.getInventory().getArmorContents().clone();
        this.loserOffhandSnapshot = new ItemStack[] { loser.getInventory().getItemInOffHand().clone() };
    }

    public ItemStack[] getLoserInventorySnapshot() {
        return loserInventorySnapshot;
    }

    public ItemStack[] getLoserArmorSnapshot() {
        return loserArmorSnapshot;
    }

    public ItemStack[] getLoserOffhandSnapshot() {
        return loserOffhandSnapshot;
    }

    public UUID getWinner() {
        return winner;
    }

    public void setWinner(UUID winner) {
        this.winner = winner;
    }

    public UUID getLoser() {
        return loser;
    }

    public void setLoser(UUID loser) {
        this.loser = loser;
    }
}

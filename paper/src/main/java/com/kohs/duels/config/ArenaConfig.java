package com.kohs.duels.config;

import org.bukkit.Location;
import org.bukkit.World;

public class ArenaConfig {

    private final String name;
    private final boolean enabled;
    private final World world;
    private final Location warningSpawn1;
    private final Location warningSpawn2;
    private final Location fightSpawn1;
    private final Location fightSpawn2;

    public ArenaConfig(String name, boolean enabled, World world,
            Location warningSpawn1, Location warningSpawn2,
            Location fightSpawn1, Location fightSpawn2) {
        this.name = name;
        this.enabled = enabled;
        this.world = world;
        this.warningSpawn1 = warningSpawn1;
        this.warningSpawn2 = warningSpawn2;
        this.fightSpawn1 = fightSpawn1;
        this.fightSpawn2 = fightSpawn2;
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public World getWorld() {
        return world;
    }

    public Location getWarningSpawn1() {
        return warningSpawn1.clone();
    }

    public Location getWarningSpawn2() {
        return warningSpawn2.clone();
    }

    public Location getFightSpawn1() {
        return fightSpawn1.clone();
    }

    public Location getFightSpawn2() {
        return fightSpawn2.clone();
    }
}

package org.bukkit.entity;

import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.projectile.ProjectileSource;

public interface Player extends OfflinePlayer, ProjectileSource {
    boolean isOnline();

    PlayerInventory getInventory();

    World getWorld();

    String getName();
}

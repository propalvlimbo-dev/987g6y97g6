package org.bukkit.entity;

import java.util.UUID;
import org.bukkit.inventory.PlayerInventory;

public interface Player {
    UUID getUniqueId();

    boolean isOnline();

    PlayerInventory getInventory();
}

package org.bukkit.entity;

import java.util.UUID;
import org.bukkit.World;

public interface Entity {
    UUID getUniqueId();

    World getWorld();
}

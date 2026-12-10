package org.bukkit;

import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;

public final class Bukkit {
    private Bukkit() {
    }

    public static boolean isPrimaryThread() {
        throw new UnsupportedOperationException();
    }

    public static BukkitScheduler getScheduler() {
        throw new UnsupportedOperationException();
    }

    public static Player getPlayerExact(String name) {
        throw new UnsupportedOperationException();
    }
}

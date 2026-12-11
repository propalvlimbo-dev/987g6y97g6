package org.bukkit.entity;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.inventory.PlayerInventory;
public interface Player {
 UUID getUniqueId();
 String getName();
 void sendMessage(String message);
 Location getLocation();
 World getWorld();
 GameMode getGameMode();
 boolean isOnline();
 boolean isDead();
 boolean hasPermission(String permission);
 PlayerInventory getInventory();
 void playSound(Location location, Sound sound, float volume, float pitch);
 boolean teleport(Location location);
}

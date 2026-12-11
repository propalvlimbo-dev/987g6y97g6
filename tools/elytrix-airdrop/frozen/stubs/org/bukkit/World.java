package org.bukkit;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
public interface World {
 String getName();
 List<Player> getPlayers();
 Block getBlockAt(int x, int y, int z);
 int getHighestBlockYAt(int x, int z);
 void spawnParticle(Particle particle, Location location, int count, double offsetX, double offsetY, double offsetZ);
 void playSound(Location location, Sound sound, float volume, float pitch);
 <T extends org.bukkit.entity.Entity> T spawn(Location location, Class<T> clazz);
 java.util.Collection<? extends org.bukkit.entity.Entity> getEntitiesByClass(Class<? extends org.bukkit.entity.Entity> clazz);
 org.bukkit.entity.Entity dropItemNaturally(Location location, org.bukkit.inventory.ItemStack item);
}

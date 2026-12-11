package org.bukkit;
import java.util.Collection;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
public final class Bukkit {
 private Bukkit(){}
 public static BukkitScheduler getScheduler(){return null;}
 public static PluginManager getPluginManager(){return null;}
 public static World getWorld(String name){return null;}
 public static Collection<? extends Player> getOnlinePlayers(){return null;}
 public static java.util.List<World> getWorlds(){return null;}
 public static org.bukkit.inventory.Inventory createInventory(org.bukkit.inventory.InventoryHolder owner, int size, String title){return null;}
 public static BossBar createBossBar(String title, BarColor color, BarStyle style, BarFlag... flags){return null;}
}

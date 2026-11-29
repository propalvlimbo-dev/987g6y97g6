package ru.rooyzee.elytrixairdrop.patch;
import java.util.*;
import org.bukkit.*;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import ru.rooyzee.elytrixairdrop.Main;
/** Remembers deaths even if the event ends before the player clicks respawn. */
public final class FireDeathSpawn implements Listener {
 private static FireDeathSpawn instance;
 private final Main plugin;
 private final Set<UUID> pending=new HashSet<>();
 private FireDeathSpawn(Main p){plugin=p;}
 public static void record(Main p,UUID id){
  if(instance==null || instance.plugin!=p){instance=new FireDeathSpawn(p);Bukkit.getPluginManager().registerEvents(instance,p);}
  instance.pending.add(id);
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void respawn(PlayerRespawnEvent e){
  if(!pending.remove(e.getPlayer().getUniqueId()))return;
  Location spawn=spawn();if(spawn!=null)e.setRespawnLocation(spawn);
  else plugin.getLogger().warning("No server spawn available for fire airdrop respawn");
 }
 private Location spawn(){
  try{
   Plugin ess=Bukkit.getPluginManager().getPlugin("EssentialsSpawn");
   if(ess!=null && ess.isEnabled()){
    Object result=ess.getClass().getMethod("getSpawn",String.class).invoke(ess,"default");
    if(result instanceof Location && ((Location)result).getWorld()!=null)return ((Location)result).clone();
   }
  }catch(ReflectiveOperationException|RuntimeException ex){plugin.getLogger().warning("Unable to read Essentials spawn: "+ex.getMessage());}
  for(World w:Bukkit.getWorlds())if(w.getEnvironment()==World.Environment.NORMAL)return w.getSpawnLocation();
  List<World> worlds=Bukkit.getWorlds();return worlds.isEmpty()?null:worlds.get(0).getSpawnLocation();
 }
 @EventHandler public void disable(PluginDisableEvent e){if(e.getPlugin()==plugin){pending.clear();HandlerList.unregisterAll(this);if(instance==this)instance=null;}}
}

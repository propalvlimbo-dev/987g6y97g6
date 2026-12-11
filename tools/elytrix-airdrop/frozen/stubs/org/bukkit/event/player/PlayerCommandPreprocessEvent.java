package org.bukkit.event.player;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
public class PlayerCommandPreprocessEvent implements Cancellable {
 public Player getPlayer(){return null;}
 public String getMessage(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

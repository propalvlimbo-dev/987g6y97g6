package org.bukkit.event.player;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.block.Action;
public class PlayerInteractEvent implements Cancellable {
 public Player getPlayer(){return null;}
 public Block getClickedBlock(){return null;}
 public Action getAction(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

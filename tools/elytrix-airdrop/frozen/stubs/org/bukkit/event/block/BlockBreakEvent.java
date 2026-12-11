package org.bukkit.event.block;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
public class BlockBreakEvent implements Cancellable {
 public Block getBlock(){return null;}
 public Player getPlayer(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

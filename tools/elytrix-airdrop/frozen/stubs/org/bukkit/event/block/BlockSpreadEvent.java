package org.bukkit.event.block;
import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
public class BlockSpreadEvent implements Cancellable {
 public Block getBlock(){return null;}
 public Block getSource(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

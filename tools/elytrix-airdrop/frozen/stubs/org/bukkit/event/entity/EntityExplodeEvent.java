package org.bukkit.event.entity;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
public class EntityExplodeEvent implements Cancellable {
 public List<Block> blockList(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

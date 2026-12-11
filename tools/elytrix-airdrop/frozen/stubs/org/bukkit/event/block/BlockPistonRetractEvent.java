package org.bukkit.event.block;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
public class BlockPistonRetractEvent implements Cancellable {
 public Block getBlock(){return null;}
 public List<Block> getBlocks(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

package org.bukkit.event.inventory;
import java.util.Set;
import org.bukkit.event.Cancellable;
import org.bukkit.inventory.InventoryView;
public class InventoryDragEvent implements Cancellable {
 public InventoryView getView(){return null;}
 public Set<Integer> getRawSlots(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

package org.bukkit.event.inventory;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.Cancellable;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
public class InventoryClickEvent implements Cancellable {
 public InventoryView getView(){return null;}
 public Inventory getClickedInventory(){return null;}
 public ItemStack getCurrentItem(){return null;}
 public ItemStack getCursor(){return null;}
 public InventoryAction getAction(){return null;}
 public HumanEntity getWhoClicked(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

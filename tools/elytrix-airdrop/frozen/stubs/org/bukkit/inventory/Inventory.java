package org.bukkit.inventory;
import java.util.HashMap;
public interface Inventory {
 HashMap<Integer, ItemStack> addItem(ItemStack... items);
 void setItem(int index, ItemStack item);
 int getSize();
 void clear();
}

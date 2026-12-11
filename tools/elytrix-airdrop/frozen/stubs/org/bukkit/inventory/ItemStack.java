package org.bukkit.inventory;
import org.bukkit.Material;
import org.bukkit.inventory.meta.ItemMeta;
public class ItemStack implements Cloneable {
 public ItemStack(Material type){}
 public Material getType(){return null;}
 public ItemMeta getItemMeta(){return null;}
 public boolean setItemMeta(ItemMeta meta){return false;}
 public ItemStack clone(){return this;}
}

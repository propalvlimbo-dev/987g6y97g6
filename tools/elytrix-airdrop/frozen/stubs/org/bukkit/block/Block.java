package org.bukkit.block;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
public interface Block {
 Material getType();
 void setType(Material type);
 Location getLocation();
 World getWorld();
 BlockState getState();
 BlockData getBlockData();
 void setBlockData(BlockData data);
 boolean isSolid();
 int getX(); int getY(); int getZ();
}

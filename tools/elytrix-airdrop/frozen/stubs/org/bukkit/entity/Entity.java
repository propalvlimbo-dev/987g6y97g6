package org.bukkit.entity;
import org.bukkit.Location;
public interface Entity {
 void remove();
 boolean isValid();
 void setPersistent(boolean persistent);
 boolean teleport(Location location);
 void setFreezeTicks(int ticks);
}

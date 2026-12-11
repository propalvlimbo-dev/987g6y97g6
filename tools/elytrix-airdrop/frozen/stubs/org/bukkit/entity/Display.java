package org.bukkit.entity;
public interface Display extends Entity {
 enum Billboard { FIXED, VERTICAL, HORIZONTAL, CENTER }
 void setBillboard(Billboard billboard);
}

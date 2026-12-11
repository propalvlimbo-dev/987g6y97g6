package org.bukkit.entity;
import org.bukkit.Color;
public interface TextDisplay extends Display {
 void setText(String text);
 void setBackgroundColor(Color color);
 void setShadowed(boolean shadowed);
 void setSeeThrough(boolean seeThrough);
}

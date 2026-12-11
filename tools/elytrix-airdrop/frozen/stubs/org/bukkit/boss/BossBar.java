package org.bukkit.boss;
import org.bukkit.entity.Player;
public interface BossBar {
 void setTitle(String title);
 void setProgress(double progress);
 void addPlayer(Player player);
 void removeAll();
 void setVisible(boolean visible);
}

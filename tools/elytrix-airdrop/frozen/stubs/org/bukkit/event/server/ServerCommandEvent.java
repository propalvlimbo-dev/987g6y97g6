package org.bukkit.event.server;
import org.bukkit.command.CommandSender;
import org.bukkit.event.Cancellable;
public class ServerCommandEvent implements Cancellable {
 public String getCommand(){return null;}
 public CommandSender getSender(){return null;}
 public boolean isCancelled(){return false;}
 public void setCancelled(boolean cancel){}
}

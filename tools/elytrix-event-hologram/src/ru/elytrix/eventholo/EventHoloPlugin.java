package ru.elytrix.eventholo;
import org.bukkit.plugin.java.JavaPlugin;
public final class EventHoloPlugin extends JavaPlugin {
 private EventExpansion expansion;
 @Override public void onEnable(){expansion=new EventExpansion(this);if(!expansion.register()){getLogger().severe("Не удалось зарегистрировать плейсхолдеры событий.");getServer().getPluginManager().disablePlugin(this);}}
 @Override public void onDisable(){if(expansion!=null)expansion.unregister();}
}

package ru.elytrix.eventdisplay;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import eu.decentsoftware.holograms.api.DecentHologramsAPI;
import eu.decentsoftware.holograms.display.DisplayService;
import eu.decentsoftware.holograms.display.DisplayBase;
import eu.decentsoftware.holograms.display.TextDisplay;
/** DH owns both displays; this plugin updates only their text, not location or styling. */
public final class EventDisplayPlugin extends JavaPlugin {
 private BukkitTask task;private EventSource source;private boolean warning;
 @Override public void onEnable(){source=new EventSource(this);task=Bukkit.getScheduler().runTaskTimer(this,this::tick,20L,20L);getLogger().info("ElytrixEventsHologram TEST3 запущен. Проверка: /eventholo status");}
 @Override public void onDisable(){if(task!=null)task.cancel();}
 public void tick(){
  try{
   DisplayService service=DecentHologramsAPI.get().getDisplayModule().getDisplayService();
   DisplayBase a=service.getDisplay("elytrix_event_title"),b=service.getDisplay("elytrix_event_body");
   if(!(a instanceof TextDisplay)||!(b instanceof TextDisplay)){if(!warning){getLogger().warning("Не найдены Text Display elytrix_event_title / elytrix_event_body в DecentHolograms/displays.");warning=true;}return;}
   TextDisplay title=(TextDisplay)a,body=(TextDisplay)b;
   if(title.getLines().size()!=1||body.getLines().size()!=3){if(!warning){getLogger().warning("В displays ожидается одна строка заголовка и три строки основного текста.");warning=true;}return;}
   warning=false;List<EventSource.Event> all=source.active();
   if(all.isEmpty()){set(body,0,source.hasError()?"&cОшибка получения событий":"&fСейчас ивентов нет");set(body,1,source.hasError()?"&7Администратор: /eventholo status":"&fПодробнее: &#F8BEFB/events");set(body,2,"&7Привет, &f{player}");return;}
   int idx=(int)((System.currentTimeMillis()/6000L)%all.size());EventSource.Event e=all.get(idx);
   set(body,0,"&#F8BEFB"+e.title+" &8» &aАктивен");set(body,1,e.coords);set(body,2,all.size()>1?"&7Активных событий: &f"+all.size()+" &8• &f{player}":"&7Удачи, &f{player}");
  }catch(RuntimeException|LinkageError ex){if(!warning){getLogger().warning("Голограмма событий не обновляется: "+ex);warning=true;}}
 }
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
  if(!sender.hasPermission("elytrixeventholo.admin")){sender.sendMessage("§cНет прав.");return true;}
  sender.sendMessage("§dElytrixEventsHologram TEST3 §7— диагностика");
  try{List<EventSource.Event> live=source.active();for(Map.Entry<String,String> e:source.states().entrySet())sender.sendMessage("§f"+e.getKey()+": §7"+e.getValue());sender.sendMessage("§fАктивных событий: §d"+live.size());
   DisplayService service=DecentHologramsAPI.get().getDisplayModule().getDisplayService();for(String id:new String[]{"elytrix_event_title","elytrix_event_body"}){DisplayBase d=service.getDisplay(id);sender.sendMessage("§f"+id+": "+(d instanceof TextDisplay?"§aнайден":"§cне найден"));if(d instanceof TextDisplay) sender.sendMessage("§7Строки: §f"+((TextDisplay)d).getLines());}
  }catch(RuntimeException|LinkageError e){sender.sendMessage("§cОшибка DH: "+e);getLogger().warning("Диагностика: "+e);}
  return true;
 }
 private static void set(TextDisplay display,int index,String value){if(!value.equals(display.getLines().get(index)))display.setLine(index,value);}
}

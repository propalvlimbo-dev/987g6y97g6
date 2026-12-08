package ru.elytrix.eventdisplay;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import eu.decentsoftware.holograms.api.DecentHologramsAPI;
import eu.decentsoftware.holograms.display.DisplayService;
import eu.decentsoftware.holograms.display.DisplayBase;
import eu.decentsoftware.holograms.display.TextDisplay;
/** DH owns both displays; this plugin updates only their text, not location or styling. */
public final class EventDisplayPlugin extends JavaPlugin {
 private BukkitTask task;private EventSource source;private boolean warning;
 @Override public void onEnable(){source=new EventSource(this);task=Bukkit.getScheduler().runTaskTimer(this,this::tick,20L,20L);}
 @Override public void onDisable(){if(task!=null)task.cancel();}
 public void tick(){
  try{
   DisplayService service=DecentHologramsAPI.get().getDisplayModule().getDisplayService();
   DisplayBase a=service.getDisplay("elytrix_event_title"),b=service.getDisplay("elytrix_event_body");
   if(!(a instanceof TextDisplay)||!(b instanceof TextDisplay)){if(!warning){getLogger().warning("Не найдены Text Display elytrix_event_title / elytrix_event_body в DecentHolograms/displays.");warning=true;}return;}
   TextDisplay title=(TextDisplay)a,body=(TextDisplay)b;
   if(title.getLines().size()!=1||body.getLines().size()!=3){if(!warning){getLogger().warning("В displays ожидается одна строка заголовка и три строки основного текста.");warning=true;}return;}
   warning=false;List<EventSource.Event> all=source.active();
   if(all.isEmpty()){set(body,0,"&fСейчас ивентов нет");set(body,1,"&fПодробнее: &#F8BEFB/events");set(body,2,"&7Привет, &f{player}");return;}
   int idx=(int)((System.currentTimeMillis()/6000L)%all.size());EventSource.Event e=all.get(idx);
   set(body,0,"&#F8BEFB"+e.title+" &8» &aАктивен");set(body,1,e.coords);set(body,2,all.size()>1?"&7Активных событий: &f"+all.size()+" &8• &f{player}":"&7Удачи, &f{player}");
  }catch(RuntimeException|LinkageError ex){if(!warning){getLogger().warning("Голограмма событий не обновляется: "+ex);warning=true;}}
 }
 private static void set(TextDisplay display,int index,String value){if(!value.equals(display.getLines().get(index)))display.setLine(index,value);}
}

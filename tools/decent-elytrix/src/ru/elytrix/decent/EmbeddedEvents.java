package ru.elytrix.decent;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import eu.decentsoftware.holograms.api.DecentHologramsAPI;
import eu.decentsoftware.holograms.display.*;
/** Runs on Bukkit's main thread. DH owns displays and their settings. */
public final class EmbeddedEvents {
 private static volatile String[] frame=new String[]{"&#F8BEFB&lАКТИВНЫХ ИВЕНТОВ НЕТ","","",""};private static BukkitTask task;private static EventSource source;private static EventFrame rotation;private static long effectFrame;private static boolean warned;
 private EmbeddedEvents(){}
 public static void prepare(JavaPlugin plugin){
  try{ElytrixStyle.enabled(plugin.getConfig().getBoolean("elytrix-style.enabled",true));Path dir=plugin.getDataFolder().toPath().resolve("displays");Files.createDirectories(dir);
   for(String name:new String[]{"elytrix_event_title.yml","elytrix_event_body.yml"}){Path dest=dir.resolve(name);if(Files.exists(dest))continue;try(InputStream in=EmbeddedEvents.class.getResourceAsStream("/elytrix-events/"+name)){if(in==null)throw new IOException("Resource missing: "+name);Files.copy(in,dest);}}
  }catch(IOException|RuntimeException ex){plugin.getLogger().warning("Elytrix displays setup: "+ex);}
 }
 public static void start(JavaPlugin plugin){stop();source=new EventSource(plugin);rotation=new EventFrame();effectFrame=0;warned=false;task=Bukkit.getScheduler().runTaskTimer(plugin,()->update(plugin),20L,4L);plugin.getLogger().info("Elytrix: голограмма событий встроена в DecentHolograms.");}
 public static void stop(){if(task!=null){task.cancel();task=null;}HolidayEffects.clear();source=null;}
 private static void update(JavaPlugin plugin){try{
  HolidayEffects.emit(effectFrame++);
  DisplayModule module=DecentHologramsAPI.get().getDisplayModule();if(module==null)throw new IllegalStateException("Display module unavailable");DisplayService service=module.getDisplayService();DisplayBase a=service.getDisplay("elytrix_event_title"),b=service.getDisplay("elytrix_event_body");
  if(!(a instanceof TextDisplay)||!(b instanceof TextDisplay))throw new IllegalStateException("elytrix_event_title/body displays not loaded");TextDisplay title=(TextDisplay)a,body=(TextDisplay)b;if(title.getLines().size()!=1||body.getLines().size()!=3)throw new IllegalStateException("Event display line count must be 1 and 3");
  List<EventSource.Event> active=source.active();frame=rotation.next(active);warned=false;
 }catch(RuntimeException|LinkageError ex){if(!warned){plugin.getLogger().warning("Elytrix event display update: "+ex);warned=true;}}}
 public static List<String> lines(List<String> original,DisplayBase d){String[] snapshot=frame;if(d.getName().equals("elytrix_event_title"))return Collections.singletonList(snapshot[0]);if(d.getName().equals("elytrix_event_body"))return Arrays.asList(snapshot[1],snapshot[2],snapshot[3]);return original;}
}

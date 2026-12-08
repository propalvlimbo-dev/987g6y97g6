package ru.elytrix.eventholo;
import java.lang.reflect.Method;
import java.util.*;
import java.util.logging.Logger;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.OfflinePlayer;
/** No hard class references to event plugins: missing or incompatible plugins show a safe status. */
public final class EventExpansion extends PlaceholderExpansion {
 private final Plugin owner;private final Map<String,String> cache=new HashMap<>();private final Set<String> logged=new HashSet<>();private long refreshed;
 public EventExpansion(Plugin owner){this.owner=owner;}
 public String getIdentifier(){return "elytrixevents";}public String getAuthor(){return "Elytrix";}public String getVersion(){return "1.0.0";}public boolean persist(){return true;}
 @Override public String onRequest(OfflinePlayer player,String key){
  if(key==null)return null;long now=System.currentTimeMillis();if(now-refreshed>=1000 || now<refreshed){refresh();refreshed=now;}
  return cache.get(key.toLowerCase(Locale.ROOT));
 }
 private void refresh(){read("airdrop",this::airdrop);read("talisman",this::talisman);read("trader",this::trader);}
 private interface Reader{Event read()throws Exception;}
 private void read(String id,Reader reader){try{Event e=reader.read();cache.put(id+"_status",e.status);cache.put(id+"_detail",e.detail);cache.put(id+"_coords",e.coords);logged.remove(id);}catch(Exception|LinkageError ex){cache.put(id+"_status","§cОшибка данных");cache.put(id+"_detail","§7Проверьте консоль");cache.put(id+"_coords","§7—");if(logged.add(id))owner.getLogger().warning("ElytrixEvents: ошибка чтения "+id+": "+ex);}}
 private static class Event{final String status,detail,coords;Event(String s,String d,String c){status=s;detail=d;coords=c;}}
 private Event absent(){return new Event("§7Не запущен","§7—","§7—");}
 private Event unavailable(){return new Event("§cПлагин выключен","§7—","§7—");}
 private Event live(String detail,Location loc){return new Event("§aАктивен","§f"+detail,loc==null?"§7Координаты неизвестны":"§fX: §d"+loc.getBlockX()+" §fY: §d"+loc.getBlockY()+" §fZ: §d"+loc.getBlockZ());}
 private Plugin plugin(String name){Plugin p=Bukkit.getPluginManager().getPlugin(name);return p!=null&&p.isEnabled()?p:null;}
 private static Object call(Object obj,String method)throws Exception{if(obj==null)throw new IllegalStateException(method+": null");Method m=obj.getClass().getMethod(method);return m.invoke(obj);}
 private Event airdrop()throws Exception{
  Plugin p=plugin("ElytrixAirdrop");if(p==null)return unavailable();Object manager=call(p,"getAirdropManager");Object active=call(manager,"getActive");if(active==null)return absent();
  Object type=call(active,"getType");String id=String.valueOf(call(type,"getId")).toLowerCase(Locale.ROOT);
  String label=switch(id){case "peaceful"->"Мирный";case "fire"->"Огненный";case "sky"->"Воздушный";default->id;};
  return live(label,(Location)call(active,"getCenter"));
 }
 private Event talisman()throws Exception{
  Plugin p=plugin("ElytrixTalisman");if(p==null)return unavailable();Object manager=call(p,"getTalismanManager");if(!Boolean.TRUE.equals(call(manager,"isRunning")))return absent();
  Object session=call(manager,"getSession");String state=String.valueOf(call(session,"getState"));if(!"RUNNING".equals(state))return absent();
  return live("Захват точки",(Location)call(session,"getTalismanBlockLocation"));
 }
 private Event trader()throws Exception{
  Plugin p=plugin("ElytrixTrader");if(p==null)return unavailable();Object manager=call(p,"traders");Object list=call(manager,"instances");if(!(list instanceof Iterable<?>))throw new IllegalStateException("instances not iterable");
  for(Object npc:(Iterable<?>)list)if(npc!=null&&Boolean.TRUE.equals(call(npc,"alive"))&&!Boolean.TRUE.equals(call(npc,"isDespawning")))return live("Опытный торговец",(Location)call(npc,"location"));return absent();
 }
}

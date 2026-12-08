package ru.elytrix.eventdisplay;
import java.util.*;
import org.bukkit.*;
import org.bukkit.plugin.Plugin;
/** Event API calls run on the server thread; a broken integration cannot block others. */
public final class EventSource {
 private final Plugin owner;private final Set<String> errors=new HashSet<>();
 public EventSource(Plugin p){owner=p;}
 public static final class Event {public final String title,detail,coords;Event(String t,String d,Location l){title=t;detail=d;coords=l==null?"&7Координаты неизвестны":"&fX: &#F8BEFB"+l.getBlockX()+" &fY: &#F8BEFB"+l.getBlockY()+" &fZ: &#F8BEFB"+l.getBlockZ();}}
 interface Reader {Event read()throws Exception;}
 private void read(List<Event> list,String name,Reader reader){try{Event event=reader.read();if(event!=null)list.add(event);errors.remove(name);}catch(Exception|LinkageError ex){if(errors.add(name))owner.getLogger().warning("Информация о событии "+name+" недоступна: "+ex);}}
 public List<Event> active(){List<Event> list=new ArrayList<>();read(list,"airdrop",this::airdrop);read(list,"talisman",this::talisman);read(list,"trader",this::trader);return list;}
 private Plugin plugin(String name){Plugin p=Bukkit.getPluginManager().getPlugin(name);return p!=null&&p.isEnabled()?p:null;}
 private static Object call(Object o,String name)throws Exception{if(o==null)throw new IllegalStateException(name+": null");return o.getClass().getMethod(name).invoke(o);}
 private Event airdrop()throws Exception{
  Plugin p=plugin("ElytrixAirdrop");if(p==null)return null;Object active=call(call(p,"getAirdropManager"),"getActive");if(active==null)return null;
  String type=String.valueOf(call(call(active,"getType"),"getId")).toLowerCase(Locale.ROOT);
  String label=switch(type){case "peaceful"->"Мирный аирдроп";case "fire"->"Огненный аирдроп";case "sky"->"Воздушный аирдроп";default->"Аирдроп";};
  return new Event(label,"&aИвент активен",(Location)call(active,"getCenter"));
 }
 private Event talisman()throws Exception{
  Plugin p=plugin("ElytrixTalisman");if(p==null)return null;Object mgr=call(p,"getTalismanManager");if(!Boolean.TRUE.equals(call(mgr,"isRunning")))return null;Object session=call(mgr,"getSession");if(!"RUNNING".equals(String.valueOf(call(session,"getState"))))return null;return new Event("Захват талисмана","&aИвент активен",(Location)call(session,"getTalismanBlockLocation"));
 }
 private Event trader()throws Exception{
  Plugin p=plugin("ElytrixTrader");if(p==null)return null;Object instances=call(call(p,"traders"),"instances");if(!(instances instanceof Iterable<?>))throw new IllegalStateException("instances not iterable");for(Object npc:(Iterable<?>)instances)if(npc!=null&&Boolean.TRUE.equals(call(npc,"alive"))&&!Boolean.TRUE.equals(call(npc,"isDespawning")))return new Event("Опытный торговец","&aТорговец активен",(Location)call(npc,"location"));return null;
 }
}

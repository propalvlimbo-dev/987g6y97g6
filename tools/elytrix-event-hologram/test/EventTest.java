import java.util.*;import java.util.logging.Logger;import org.bukkit.*;import org.bukkit.plugin.*;import ru.elytrix.eventholo.EventExpansion;
public class EventTest {
 public static class P implements Plugin {public boolean enabled=true;public boolean isEnabled(){return enabled;}public Logger getLogger(){return Logger.getLogger("event-test");}}
 public static class PM implements PluginManager{Map<String,Plugin> all=new HashMap<>();public Plugin getPlugin(String n){return all.get(n);}public void disablePlugin(Plugin p){}}
 public static class Air extends P {public AirManager mgr=new AirManager();public AirManager getAirdropManager(){return mgr;}}
 public static class AirManager{public Drop active;public Drop getActive(){return active;}}
 public static class Drop{public Type getType(){return new Type();}public Location getCenter(){return new Location(-10,80,22);}}
 public static class Type{public String getId(){return "fire";}}
 public static class Tal extends P{public TalManager mgr=new TalManager();public TalManager getTalismanManager(){return mgr;}}
 public static class TalManager{boolean running;Session session=new Session();public boolean isRunning(){return running;}public Session getSession(){return session;}}
 public static class Session{String state="RUNNING";public String getState(){return state;}public Location getTalismanBlockLocation(){return new Location(20,71,-17);}}
 public static class Trader extends P{public TraderManager mgr=new TraderManager();public TraderManager traders(){return mgr;}}
 public static class TraderManager{List<Npc> all=new ArrayList<>();public List<Npc> instances(){return all;}}
 public static class Npc{boolean alive=true,despawning;public boolean alive(){return alive;}public boolean isDespawning(){return despawning;}public Location location(){return new Location(3,64,4);}}
 static void check(boolean v){if(!v)throw new AssertionError();}
 static EventExpansion fresh(){return new EventExpansion(new P());}
 public static void main(String[]a){PM pm=new PM();Bukkit.manager=pm;EventExpansion x=fresh();check(x.onRequest(null,"airdrop_status").contains("выключен"));check(x.onRequest(null,"unknown")==null);Air air=new Air();Tal tal=new Tal();Trader tr=new Trader();pm.all.put("ElytrixAirdrop",air);pm.all.put("ElytrixTalisman",tal);pm.all.put("ElytrixTrader",tr);x=fresh();check(x.onRequest(null,"airdrop_status").contains("Не запущен"));check(x.onRequest(null,"talisman_status").contains("Не запущен"));check(x.onRequest(null,"trader_status").contains("Не запущен"));air.mgr.active=new Drop();tal.mgr.running=true;Npc npc=new Npc();tr.mgr.all.add(npc);x=fresh();check(x.onRequest(null,"airdrop_status").contains("Активен"));check(x.onRequest(null,"airdrop_detail").contains("Огненный"));check(x.onRequest(null,"airdrop_coords").contains("-10"));check(x.onRequest(null,"talisman_coords").contains("-17"));check(x.onRequest(null,"trader_coords").contains("64"));npc.despawning=true;tal.mgr.session.state="ENDING";x=fresh();check(x.onRequest(null,"trader_status").contains("Не запущен"));check(x.onRequest(null,"talisman_status").contains("Не запущен"));tr.enabled=false;check(fresh().onRequest(null,"trader_status").contains("выключен"));pm.all.put("ElytrixTalisman",new P());check(fresh().onRequest(null,"talisman_status").contains("Ошибка"));System.out.println("Inactive/active, independent events, coordinates, disabled/incompatible plugins and ending states OK");}
}

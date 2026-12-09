package ru.elytrix.decent;
import java.util.*;import org.bukkit.*;import org.bukkit.entity.Player;
public class HolidayEffectsTest {
 static class Viewer implements Player{Location l;int snow,dust;Viewer(double x,double y,double z){l=new Location(x,y,z);}public Location getLocation(){return l;}public void spawnParticle(Particle p,double x,double y,double z,int count,double dx,double dy,double dz,double extra){if(p==Particle.SNOWFLAKE)snow+=count;}public <T> void spawnParticle(Particle p,double x,double y,double z,int count,double dx,double dy,double dz,double extra,T data){if(p==Particle.DUST)dust+=count;}}
 static class TestWorld implements World{boolean loaded;List<Player> viewers=new ArrayList<>();public boolean isChunkLoaded(int x,int z){if(x!=1||z!=-2)throw new AssertionError();return loaded;}public List<Player> getPlayers(){return viewers;}}
 public static void main(String[]a){Bukkit.world=null;HolidayEffects.emit(0);TestWorld w=new TestWorld();Bukkit.world=w;Viewer near=new Viewer(27,51,-17),far=new Viewer(100,51,-17);w.viewers.add(near);w.viewers.add(far);HolidayEffects.emit(1);if(near.snow!=0)throw new AssertionError();w.loaded=true;HolidayEffects.emit(2);if(near.snow!=2||near.dust!=2||far.snow!=0||far.dust!=0)throw new AssertionError();System.out.println("Holiday particles: loaded chunk, nearby player and bounded count verified");}
}

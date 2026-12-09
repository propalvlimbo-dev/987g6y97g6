package ru.elytrix.decent;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.Particle;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.Location;
/** Ephemeral particle packets only: no persistent entities, blocks or chunk loading. */
public final class HolidayEffects {
 private static final Particle.DustOptions RED=new Particle.DustOptions(Color.fromRGB(244,67,90),0.8f);
 private static final Particle.DustOptions GREEN=new Particle.DustOptions(Color.fromRGB(92,226,142),0.8f);
 private HolidayEffects(){}
 public static void emit(long frame){
  World w=Bukkit.getWorld("spawn");if(w==null||!w.isChunkLoaded(1,-2))return;
  double angle=frame*0.20;
  for(Player p:w.getPlayers()){
   Location loc=p.getLocation();double dx=loc.getX()-27,dy=loc.getY()-51,dz=loc.getZ()+17;
   if(dx*dx+dy*dy+dz*dz>32*32)continue;
   for(int j=0;j<2;j++){
    double a=angle+j*Math.PI,x=27+1.35*Math.cos(a),z=-17+1.35*Math.sin(a),y=51.25+(0.5+0.5*Math.sin(angle*0.4+j*Math.PI))*1.65;
    p.spawnParticle(Particle.SNOWFLAKE,x,y,z,1,0,0,0,0);
    p.spawnParticle(Particle.DUST,x,y,z,1,0,0,0,0,j==0?RED:GREEN);
   }
  }
 }
}

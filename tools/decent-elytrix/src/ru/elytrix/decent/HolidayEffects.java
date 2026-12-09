package ru.elytrix.decent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
/** Small snowballs trace smooth, periodic paths above the event hologram; no particles or real items. */
public final class HolidayEffects {
 private static final ItemDisplay[] snow=new ItemDisplay[4];
 private static final int PERIOD=180;
 private HolidayEffects(){}
 public static void clear(){for(int i=0;i<snow.length;i++){if(snow[i]!=null){snow[i].remove();snow[i]=null;}}}
 public static void emit(long frame){
  World world=Bukkit.getWorld("spawn");if(world==null||!world.isChunkLoaded(1,-2)){clear();return;}
  for(int i=0;i<snow.length;i++)if(snow[i]==null||!snow[i].isValid()||snow[i].getWorld()!=world){
   clear();
   try{for(int j=0;j<snow.length;j++){snow[j]=world.spawn(position(world,frame,j),ItemDisplay.class,display->{
    display.setPersistent(false);display.setGravity(false);display.setItemStack(new ItemStack(Material.SNOWBALL));display.setBillboard(Display.Billboard.CENTER);display.setViewRange(0.5f);display.setTeleportDuration(4);
    Transformation transform=display.getTransformation();transform.getScale().set(0.22f);display.setTransformation(transform);
   });}}catch(RuntimeException|LinkageError e){clear();throw e;}
   break;
  }
  for(int i=0;i<snow.length;i++)snow[i].teleport(position(world,frame,i));
 }
 private static Location position(World world,long frame,int index){
  double angle=(frame%PERIOD)*2.0*Math.PI/PERIOD+index*Math.PI/2;
  return new Location(world,27+0.9*Math.cos(angle),52.90+0.28*Math.sin(angle),-17+0.65*Math.sin(angle));
 }
}

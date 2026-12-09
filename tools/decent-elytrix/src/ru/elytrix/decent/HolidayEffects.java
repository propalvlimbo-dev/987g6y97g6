package ru.elytrix.decent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
/** A few lightweight snowball displays fall above the event hologram; no particles or real items. */
public final class HolidayEffects {
 private static final ItemDisplay[] snow=new ItemDisplay[4];
 private static final int PERIOD=45;
 private static final double[] X={-0.65,-0.2,0.35,0.7},Z={-0.45,0.42,-0.55,0.32};
 private HolidayEffects(){}
 public static void clear(){for(int i=0;i<snow.length;i++){if(snow[i]!=null){snow[i].remove();snow[i]=null;}}}
 public static void emit(long frame){
  World world=Bukkit.getWorld("spawn");if(world==null||!world.isChunkLoaded(1,-2)){clear();return;}
  for(int i=0;i<snow.length;i++)if(snow[i]==null||!snow[i].isValid()||snow[i].getWorld()!=world){
   clear();
   try{for(int j=0;j<snow.length;j++){snow[j]=world.spawn(position(world,frame,j),ItemDisplay.class,display->{
    display.setPersistent(false);display.setGravity(false);display.setItemStack(new ItemStack(Material.SNOWBALL));display.setBillboard(Display.Billboard.CENTER);display.setViewRange(0.5f);display.setTeleportDuration(4);
    Transformation transform=display.getTransformation();transform.getScale().set(0.32f);display.setTransformation(transform);
   });}}catch(RuntimeException|LinkageError e){clear();throw e;}
   break;
  }
  for(int i=0;i<snow.length;i++){
   boolean wrap=phase(frame,i)==0;
   if(wrap)snow[i].setTeleportDuration(0);
   snow[i].teleport(position(world,frame,i));
   if(wrap)snow[i].setTeleportDuration(4);
  }
 }
 private static int phase(long frame,int index){return (int)((frame+index*11L)%PERIOD);}
 private static Location position(World world,long frame,int index){return new Location(world,27+X[index],53.25-1.35*phase(frame,index)/(PERIOD-1),-17+Z[index]);}
}

package ru.elytrix.decent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.util.Transformation;
/** Three tiny non-persistent, non-collidable block displays, no particles or chunk loading. */
public final class HolidayEffects {
 private static final BlockDisplay[] decorations=new BlockDisplay[3];
 private static final Material[] MATERIALS={Material.RED_WOOL,Material.GREEN_WOOL,Material.SNOW_BLOCK};
 private HolidayEffects(){}
 public static void clear(){for(int i=0;i<decorations.length;i++){if(decorations[i]!=null){decorations[i].remove();decorations[i]=null;}}}
 public static void emit(long frame){
  World world=Bukkit.getWorld("spawn");if(world==null||!world.isChunkLoaded(1,-2)){clear();return;}
  for(int i=0;i<decorations.length;i++)if(decorations[i]==null||!decorations[i].isValid()||decorations[i].getWorld()!=world){
   clear();
   try{for(int j=0;j<decorations.length;j++){final int index=j;decorations[j]=world.spawn(position(world,frame,j),BlockDisplay.class,display->{
    display.setPersistent(false);display.setGravity(false);display.setBlock(Bukkit.createBlockData(MATERIALS[index]));display.setViewRange(0.5f);display.setTeleportDuration(4);
    Transformation transform=display.getTransformation();transform.getScale().set(0.17f);transform.getTranslation().set(-0.085f,-0.085f,-0.085f);display.setTransformation(transform);
   });}}catch(RuntimeException|LinkageError e){clear();throw e;}
   break;
  }
  for(int i=0;i<decorations.length;i++)decorations[i].teleport(position(world,frame,i));
 }
 private static Location position(World world,long frame,int index){double a=frame*0.07+index*Math.PI*2/3;return new Location(world,27+1.45*Math.cos(a),51.8+0.34*Math.sin(a*1.4),-17+0.85*Math.sin(a));}
}

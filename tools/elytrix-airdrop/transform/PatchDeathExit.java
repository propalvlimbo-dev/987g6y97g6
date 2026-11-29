import java.nio.file.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;
/** Surgical TEST23 update; original classes other than FireArena stay byte-for-byte unchanged. */
public class PatchDeathExit implements Opcodes {
 static String A="ru/rooyzee/elytrixairdrop/patch/FireArena", P="ru/rooyzee/elytrixairdrop/Main",H="ru/rooyzee/elytrixairdrop/patch/FireDeathSpawn";
 static void reset(MethodNode m){m.instructions.clear();m.tryCatchBlocks.clear();if(m.localVariables!=null)m.localVariables.clear();}
 public static void main(String[]args)throws Exception{
  Path f=Paths.get(args[0],A+".class");ClassNode c=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(c,0);int death=0,respawn=0,text=0;
  for(MethodNode m:c.methods){
   if(m.name.equals("death")&&m.desc.equals("(Lorg/bukkit/event/entity/PlayerDeathEvent;)V")){
    reset(m);InsnList a=m.instructions;LabelNode found=new LabelNode();
    a.add(new VarInsnNode(ALOAD,1));a.add(new MethodInsnNode(INVOKEVIRTUAL,"org/bukkit/event/entity/PlayerDeathEvent","getEntity","()Lorg/bukkit/entity/Player;",false));a.add(new MethodInsnNode(INVOKEINTERFACE,"org/bukkit/entity/Player","getUniqueId","()Ljava/util/UUID;",true));a.add(new VarInsnNode(ASTORE,2));
    a.add(new VarInsnNode(ALOAD,0));a.add(new FieldInsnNode(GETFIELD,A,"locked","Ljava/util/Map;"));a.add(new VarInsnNode(ALOAD,2));a.add(new MethodInsnNode(INVOKEINTERFACE,"java/util/Map","containsKey","(Ljava/lang/Object;)Z",true));a.add(new JumpInsnNode(IFNE,found));a.add(new InsnNode(RETURN));a.add(found);a.add(new FrameNode(F_APPEND,1,new Object[]{"java/util/UUID"},0,null));
    a.add(new VarInsnNode(ALOAD,0));a.add(new VarInsnNode(ALOAD,2));a.add(new MethodInsnNode(INVOKEVIRTUAL,A,"release","(Ljava/util/UUID;)V",false));a.add(new VarInsnNode(ALOAD,0));a.add(new FieldInsnNode(GETFIELD,A,"plugin","L"+P+";"));a.add(new VarInsnNode(ALOAD,2));a.add(new MethodInsnNode(INVOKESTATIC,H,"record","(L"+P+";Ljava/util/UUID;)V",false));a.add(new InsnNode(RETURN));death++;
   }else if(m.name.equals("respawn")&&m.desc.equals("(Lorg/bukkit/event/player/PlayerRespawnEvent;)V")){reset(m);m.instructions.add(new InsnNode(RETURN));respawn++;}
   for(AbstractInsnNode n:m.instructions)if(n instanceof LdcInsnNode&&((LdcInsnNode)n).cst instanceof String){LdcInsnNode l=(LdcInsnNode)n;String v=(String)l.cst;if(v.contains("Преграда откроется, когда заберут лут")){l.cst=v.replace("Преграда откроется, когда заберут лут","После смерти вы попадёте на спавн");text++;}else if(v.contains("Выход откроется, когда сундук полностью оберут.")){l.cst=v.replace("Выход откроется, когда сундук полностью оберут.","Уйти можно после смерти или когда весь лут заберут.");text++;}else if(v.contains("Преграда откроется после сбора всего лута!")){l.cst=v.replace("Преграда откроется после сбора всего лута!","Уйти можно после смерти или когда весь лут заберут!");text++;}}
  }
  if(death!=1||respawn!=1||text!=3)throw new IllegalStateException("hooks "+death+" "+respawn+" "+text);
  ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(w);Files.write(f,w.toByteArray());System.out.println("Fire arena death release and respawn hook OK");
 }
}

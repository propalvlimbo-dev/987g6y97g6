import java.nio.file.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;import org.objectweb.asm.tree.analysis.*;
public class PatchTrapDamage implements Opcodes {
 static AbstractInsnNode prev(AbstractInsnNode n){do{n=n.getPrevious();}while(n!=null&&n.getOpcode()<0);return n;}
 public static void main(String[] args)throws Exception{
  Path p=Path.of(args[0],"ru/rooyzee/elytrixitem/item/impl/ExplosiveTrapListener.class");ClassNode c=new ClassNode();new ClassReader(Files.readAllBytes(p)).accept(c,0);int removed=0,cooldown=0;
  for(MethodNode m:c.methods)if(m.name.equals("tick")&&m.desc.equals("()V"))for(AbstractInsnNode n:m.instructions.toArray()){
   if(n instanceof MethodInsnNode call&&call.owner.equals("org/bukkit/entity/Player")&&call.name.equals("damage")&&call.desc.equals("(D)V")){
    AbstractInsnNode amount=prev(n),receiver=prev(amount);if(!(amount instanceof LdcInsnNode v)||!(v.cst instanceof Double)||((Double)v.cst)!=0.35||!(receiver instanceof VarInsnNode var)||var.getOpcode()!=ALOAD)throw new IllegalStateException("Unexpected damage sequence");
    m.instructions.remove(receiver);m.instructions.remove(amount);m.instructions.remove(n);removed++;
   }
   if(n instanceof MethodInsnNode call&&call.owner.equals("org/bukkit/entity/Player")&&call.name.equals("setCooldown"))cooldown++;
  }
  if(removed!=1||cooldown!=1)throw new IllegalStateException("Unexpected damage/cooldown: "+removed+"/"+cooldown);
  ClassWriter out=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(out);Files.write(p,out.toByteArray());
  ClassNode verify=new ClassNode();new ClassReader(Files.readAllBytes(p)).accept(verify,0);for(MethodNode m:verify.methods)if((m.access&(ACC_ABSTRACT|ACC_NATIVE))==0)new Analyzer<BasicValue>(new BasicVerifier()).analyze(verify.name,m);
  System.out.println("Removed only trap tick damage; pearl cooldown retained; bytecode verified.");
 }
}

import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Adds FrozenGift.install(plugin) at the first RETURN of Main.onEnable. */
public class AddFrozenHook implements Opcodes {
    public static void main(String[] args) throws Exception {
        Path main = Paths.get(args[0]).resolve("ru/rooyzee/elytrixairdrop/Main.class");
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(main)).accept(node, 0);
        boolean done = false;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("onEnable")) continue;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == RETURN) {
                    InsnList add = new InsnList();
                    add.add(new VarInsnNode(ALOAD, 0));
                    add.add(new MethodInsnNode(INVOKESTATIC, "ru/rooyzee/elytrixairdrop/patch/FrozenGift", "install",
                        "(Lru/rooyzee/elytrixairdrop/Main;)V", false));
                    method.instructions.insertBefore(insn, add);
                    done = true;
                    break;
                }
            }
        }
        if (!done) throw new IllegalStateException("Main.onEnable RETURN not found");
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.write(main, writer.toByteArray());
        System.out.println("FrozenGift hook added to Main.onEnable");
    }
}

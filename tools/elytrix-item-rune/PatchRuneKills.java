import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

/**
 * ElytrixItem fix10: rune ("шар") awakening progress must only count
 * when the dead entity is a player, not any mob.
 *
 * In OffhandBonusListener.onDeath(EntityDeathEvent) the original code only
 * looks at victim.getKiller() and never checks the victim type, so killing
 * any LivingEntity with a killer advances the rune kill counter.
 * This patch inserts at the very start of onDeath:
 *   if (!(event.getEntity() instanceof Player)) return;
 * PlayerDeathEvent extends EntityDeathEvent and Player implements
 * LivingEntity, so player kills keep flowing into the original logic.
 */
public final class PatchRuneKills implements Opcodes {
    private static final String LISTENER =
            "ru/rooyzee/elytrixitem/item/impl/OffhandBonusListener.class";
    private static final String EVENT = "org/bukkit/event/entity/EntityDeathEvent";
    private static final String PLAYER = "org/bukkit/entity/Player";

    public static void main(String[] args) throws Exception {
        Path jarDir = Path.of(args[0]);
        Path classFile = jarDir.resolve(LISTENER);
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(classFile)).accept(node, 0);

        MethodNode onDeath = null;
        for (MethodNode method : node.methods) {
            if (method.name.equals("onDeath")
                    && method.desc.equals("(Lorg/bukkit/event/entity/EntityDeathEvent;)V")) {
                onDeath = method;
                break;
            }
        }
        if (onDeath == null) throw new IllegalStateException("onDeath method not found");

        int killerCalls = 0;
        int playerChecks = 0;
        for (AbstractInsnNode insn : onDeath.instructions) {
            if (insn instanceof MethodInsnNode call
                    && call.name.equals("getKiller")) {
                killerCalls++;
            }
            if (insn instanceof TypeInsnNode type
                    && type.getOpcode() == INSTANCEOF
                    && type.desc.equals(PLAYER)) {
                playerChecks++;
            }
        }
        if (killerCalls != 1) {
            throw new IllegalStateException("Expected exactly one getKiller call, found " + killerCalls);
        }
        if (playerChecks != 0) {
            throw new IllegalStateException("Player victim check already present; base is not fix9");
        }

        LabelNode isPlayer = new LabelNode();
        InsnList guard = new InsnList();
        guard.add(new VarInsnNode(ALOAD, 1));
        guard.add(new MethodInsnNode(INVOKEVIRTUAL, EVENT, "getEntity",
                "()Lorg/bukkit/entity/LivingEntity;", false));
        guard.add(new TypeInsnNode(INSTANCEOF, PLAYER));
        guard.add(new JumpInsnNode(IFNE, isPlayer));
        guard.add(new InsnNode(RETURN));
        // At the jump target the stack is empty and locals are unchanged.
        guard.add(new FrameNode(F_SAME, 0, null, 0, null));
        guard.add(isPlayer);
        onDeath.instructions.insert(guard);

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.write(classFile, writer.toByteArray());

        // Verify: re-read, confirm the guard is the first real instruction
        // sequence and the bytecode passes ASM's basic verifier.
        ClassNode verify = new ClassNode();
        new ClassReader(Files.readAllBytes(classFile)).accept(verify, 0);
        for (MethodNode method : verify.methods) {
            if ((method.access & (ACC_ABSTRACT | ACC_NATIVE)) == 0) {
                new Analyzer<BasicValue>(new BasicVerifier()).analyze(verify.name, method);
            }
        }
        MethodNode checked = null;
        for (MethodNode method : verify.methods) {
            if (method.name.equals("onDeath")) checked = method;
        }
        int checks = 0;
        AbstractInsnNode first = null;
        for (AbstractInsnNode insn : checked.instructions) {
            if (insn.getOpcode() >= 0) { first = insn; break; }
        }
        for (AbstractInsnNode insn : checked.instructions) {
            if (insn instanceof TypeInsnNode type
                    && type.getOpcode() == INSTANCEOF
                    && type.desc.equals(PLAYER)) {
                checks++;
            }
        }
        if (checks != 1 || first == null || first.getOpcode() != ALOAD) {
            throw new IllegalStateException("Patched onDeath verification failed");
        }
        System.out.println("Rune kill counter now requires a player victim; bytecode verified.");
    }
}

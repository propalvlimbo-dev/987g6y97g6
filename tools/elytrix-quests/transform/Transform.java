import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class Transform {
    private static int enchantmentFixes;
    private static int orderedSaveCalls;
    private static int annotationFixes;
    private static int uniqueProgressFixes;
    private static boolean craftTruncated;
    private static boolean anvilDisabled;
    private static boolean chatBridged;
    private static boolean kitClaimPatched;
    private static boolean kitListPatched;
    private static boolean auctionBridged;
    private static boolean cooldownFreezePatched;
    private static boolean cooldownResumePatched;
    private static boolean levelCooldownPatched;
    private static int textureFixes;

    private static final String OLD_LEVEL4_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNzRhNWRiOGVhNzk3N2M3Zjk2YTY4ZGZlMWZhNDliNjZlYWZiZWNkMzgxMWE2YjZkM2QxNzdkZGE1Zjk0MjMxMyJ9fX0=";
    private static final String NEW_YEAR_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTQ2YWI3MjYxZGEzMTdiMTVjZjNmNjE5YmI5ZGFmNzkyZTI3N2NmZGE4NjU3MjlkYTUyODI3OWVjMzE4ZjgifX19";

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("usage: Transform <input.jar> <output.jar> <resources-dir> <helpers-classes-dir>");
        }
        Path input = Paths.get(args[0]);
        Path output = Paths.get(args[1]);
        Path resources = Paths.get(args[2]);
        Path helpersDir = Paths.get(args[3]);
        Map<String, byte[]> helpers = new TreeMap<>();
        try (var stream = Files.walk(helpersDir)) {
            for (Path file : stream.filter(Files::isRegularFile).toList()) {
                String name = helpersDir.relativize(file).toString().replace('\\', '/');
                if (name.startsWith("ru/rooyzee/elytrixquests/patch/") && name.endsWith(".class")) {
                    helpers.put(name, Files.readAllBytes(file));
                }
            }
        }
        if (helpers.size() != 4) {
            throw new IllegalStateException("Expected 4 patch helper classes, found " + helpers.keySet());
        }
        byte[] quests = Files.readAllBytes(resources.resolve("quests.yml"));
        byte[] config = Files.readAllBytes(resources.resolve("config.yml"));
        Files.createDirectories(output.toAbsolutePath().getParent());

        try (JarFile jar = new JarFile(input.toFile());
             JarOutputStream out = new JarOutputStream(new BufferedOutputStream(Files.newOutputStream(output)))) {
            Set<String> written = new HashSet<>();
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                byte[] data;
                try (InputStream in = jar.getInputStream(entry)) {
                    data = in.readAllBytes();
                }
                String name = entry.getName();
                switch (name) {
                    case "plugin.yml" -> data = patchPluginYml(data);
                    case "quests.yml" -> data = quests;
                    case "config.yml" -> data = config;
                    case "ru/rooyzee/elytrixquests/util/ItemBuilder.class" -> data = patchItemBuilder(data);
                    case "ru/rooyzee/elytrixquests/database/PlayerDataDAO.class" -> data = patchDao(data);
                    case "ru/rooyzee/elytrixquests/listener/QuestTrackingListener.class" -> data = patchTrackingListener(data);
                    case "ru/rooyzee/elytrixquests/quest/QuestManager.class" -> data = patchQuestManager(data);
                    case "ru/rooyzee/elytrixquests/gui/LevelsMenu.class" -> data = patchLevelsMenu(data);
                    case "ru/rooyzee/elytrixquests/listener/PlayerQuitListener.class" -> data = patchQuitListener(data);
                    default -> {
                    }
                }
                write(out, written, name, data);
            }
            for (Map.Entry<String, byte[]> helper : helpers.entrySet()) {
                write(out, written, helper.getKey(), helper.getValue());
            }
        }

        if (enchantmentFixes != 1) throw new IllegalStateException("Enchantment fix count=" + enchantmentFixes);
        if (orderedSaveCalls != 3) throw new IllegalStateException("DAO save call count=" + orderedSaveCalls);
        if (annotationFixes != 13) throw new IllegalStateException("Event annotation fix count=" + annotationFixes);
        if (uniqueProgressFixes != 2) throw new IllegalStateException("Unique progress fix count=" + uniqueProgressFixes);
        if (!craftTruncated || !anvilDisabled || !chatBridged) {
            throw new IllegalStateException("Listener body patch missing: craft=" + craftTruncated
                    + ", anvil=" + anvilDisabled + ", chat=" + chatBridged);
        }
        if (!kitClaimPatched || !kitListPatched || !auctionBridged || !cooldownFreezePatched
                || !cooldownResumePatched || !levelCooldownPatched || textureFixes != 1) {
            throw new IllegalStateException("TEST2 patch missing: kitClaim=" + kitClaimPatched
                    + ", kitList=" + kitListPatched + ", auction=" + auctionBridged
                    + ", freeze=" + cooldownFreezePatched + ", resume=" + cooldownResumePatched
                    + ", levelCooldown=" + levelCooldownPatched + ", texture=" + textureFixes);
        }
        System.out.println("ElytrixQuests 1.21.4 patch applied: enchantment=" + enchantmentFixes
                + ", orderedSaves=" + orderedSaveCalls + ", eventAnnotations=" + annotationFixes
                + ", uniqueProgress=" + uniqueProgressFixes + ", helpers=" + helpers.size());
    }

    private static void write(JarOutputStream out, Set<String> written, String name, byte[] data) throws IOException {
        if (!written.add(name)) {
            throw new IllegalStateException("Duplicate JAR entry " + name);
        }
        JarEntry entry = new JarEntry(name);
        entry.setTime(0L);
        out.putNextEntry(entry);
        out.write(data);
        out.closeEntry();
    }

    private static byte[] patchPluginYml(byte[] data) {
        String text = new String(data, StandardCharsets.UTF_8);
        if (!text.contains("api-version: '1.16'") || !text.contains("version: '1.0.0'")) {
            throw new IllegalStateException("Unexpected plugin.yml");
        }
        text = text.replace("api-version: '1.16'", "api-version: '1.21.4'");
        text = text.replace("version: '1.0.0'", "version: '1.0.0-1.21.4-test3'");
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] patchItemBuilder(byte[] data) {
        ClassNode node = read(data);
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof FieldInsnNode field
                        && field.owner.equals("org/bukkit/enchantments/Enchantment")
                        && field.name.equals("DURABILITY")) {
                    field.name = "UNBREAKING";
                    enchantmentFixes++;
                }
            }
        }
        return write(node, data);
    }

    private static byte[] patchDao(byte[] data) {
        ClassNode node = read(data);
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.owner.equals("org/bukkit/scheduler/BukkitScheduler")
                        && call.name.equals("runTaskAsynchronously")) {
                    // Bukkit's main-thread scheduler is FIFO for this plugin's tasks. The original
                    // async writes carried stale snapshots and could overwrite a newer CLAIMED row.
                    call.name = "runTask";
                    orderedSaveCalls++;
                }
            }
        }
        return write(node, data);
    }

    private static byte[] patchTrackingListener(byte[] data) {
        ClassNode node = read(data);
        Set<String> monitored = Set.of(
                "onBlockBreak", "onBlockPlace", "onCraft", "onInventoryClick", "onSmelt",
                "onFish", "onEnchant", "onTame", "onBreed", "onShear", "onConsume",
                "onPickup", "onPotion");
        for (MethodNode method : node.methods) {
            if (monitored.contains(method.name)) {
                patchEventHandler(method);
                annotationFixes++;
            }
            if (method.name.equals("onCommand")) {
                InsnList insert = new InsnList();
                insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
                insert.add(new FieldInsnNode(Opcodes.GETFIELD,
                        "ru/rooyzee/elytrixquests/listener/QuestTrackingListener", "plugin",
                        "Lru/rooyzee/elytrixquests/Main;"));
                insert.add(new VarInsnNode(Opcodes.ALOAD, 1));
                insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "ru/rooyzee/elytrixquests/patch/AuctionSellBridge", "check",
                        "(Lru/rooyzee/elytrixquests/Main;Lorg/bukkit/event/player/PlayerCommandPreprocessEvent;)V", false));
                method.instructions.insert(insert);
                auctionBridged = true;
            }
            if (method.name.equals("onCraft")) {
                truncateAfterFirstProgressCall(method);
            } else if (method.name.equals("onSunHelmetAnvil")) {
                method.instructions.clear();
                method.instructions.add(new InsnNode(Opcodes.RETURN));
                method.tryCatchBlocks.clear();
                if (method.localVariables != null) method.localVariables.clear();
                anvilDisabled = true;
            } else if (method.name.equals("onChat")) {
                method.instructions.clear();
                InsnList list = method.instructions;
                list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                list.add(new FieldInsnNode(Opcodes.GETFIELD,
                        "ru/rooyzee/elytrixquests/listener/QuestTrackingListener", "plugin",
                        "Lru/rooyzee/elytrixquests/Main;"));
                list.add(new VarInsnNode(Opcodes.ALOAD, 1));
                list.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                        "org/bukkit/event/player/AsyncPlayerChatEvent", "getPlayer",
                        "()Lorg/bukkit/entity/Player;", false));
                list.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "ru/rooyzee/elytrixquests/patch/AsyncChatBridge", "handle",
                        "(Lru/rooyzee/elytrixquests/Main;Lorg/bukkit/entity/Player;)V", false));
                list.add(new InsnNode(Opcodes.RETURN));
                method.tryCatchBlocks.clear();
                if (method.localVariables != null) method.localVariables.clear();
                chatBridged = true;
            }
        }
        return write(node, data);
    }

    private static void patchEventHandler(MethodNode method) {
        if (method.visibleAnnotations == null) {
            throw new IllegalStateException("Missing EventHandler annotation on " + method.name);
        }
        for (AnnotationNode annotation : method.visibleAnnotations) {
            if (!annotation.desc.equals("Lorg/bukkit/event/EventHandler;")) {
                continue;
            }
            if (annotation.values == null) {
                annotation.values = new ArrayList<>();
            }
            setAnnotationValue(annotation, "priority",
                    new String[]{"Lorg/bukkit/event/EventPriority;", "MONITOR"});
            setAnnotationValue(annotation, "ignoreCancelled", Boolean.TRUE);
            return;
        }
        throw new IllegalStateException("Missing EventHandler annotation on " + method.name);
    }

    private static void setAnnotationValue(AnnotationNode annotation, String name, Object value) {
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if (name.equals(annotation.values.get(i))) {
                annotation.values.set(i + 1, value);
                return;
            }
        }
        annotation.values.add(name);
        annotation.values.add(value);
    }

    private static void truncateAfterFirstProgressCall(MethodNode method) {
        AbstractInsnNode call = null;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode m
                    && m.owner.equals("ru/rooyzee/elytrixquests/quest/QuestManager")
                    && m.name.equals("incrementProgress")) {
                call = insn;
                break;
            }
        }
        if (call == null) {
            throw new IllegalStateException("onCraft progress call not found");
        }
        AbstractInsnNode next;
        while ((next = call.getNext()) != null) {
            method.instructions.remove(next);
        }
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
        craftTruncated = true;
    }

    private static byte[] patchLevelsMenu(byte[] data) {
        ClassNode node = read(data);
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof LdcInsnNode ldc && OLD_LEVEL4_TEXTURE.equals(ldc.cst)) {
                    ldc.cst = NEW_YEAR_TEXTURE;
                    textureFixes++;
                }
            }
        }
        return write(node, data);
    }

    private static byte[] patchQuitListener(byte[] data) {
        ClassNode node = read(data);
        for (MethodNode method : node.methods) {
            if (!method.name.equals("onQuit")) {
                continue;
            }
            InsnList insert = new InsnList();
            insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
            insert.add(new FieldInsnNode(Opcodes.GETFIELD,
                    "ru/rooyzee/elytrixquests/listener/PlayerQuitListener", "plugin",
                    "Lru/rooyzee/elytrixquests/Main;"));
            insert.add(new VarInsnNode(Opcodes.ALOAD, 1));
            insert.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "org/bukkit/event/player/PlayerQuitEvent", "getPlayer",
                    "()Lorg/bukkit/entity/Player;", false));
            insert.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "org/bukkit/entity/Player", "getUniqueId", "()Ljava/util/UUID;", true));
            insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "ru/rooyzee/elytrixquests/patch/OnlineCooldowns", "freeze",
                    "(Lru/rooyzee/elytrixquests/Main;Ljava/util/UUID;)V", false));
            method.instructions.insert(insert);
            cooldownFreezePatched = true;
        }
        return write(node, data);
    }

    private static void replaceKitClaim(MethodNode method) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
        InsnList list = method.instructions;
        LabelNode done = new LabelNode();
        list.add(new VarInsnNode(Opcodes.ALOAD, 1));
        list.add(new JumpInsnNode(Opcodes.IFNULL, done));
        list.add(new VarInsnNode(Opcodes.ALOAD, 2));
        list.add(new JumpInsnNode(Opcodes.IFNULL, done));
        list.add(new VarInsnNode(Opcodes.ALOAD, 2));
        list.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "isEmpty", "()Z", false));
        list.add(new JumpInsnNode(Opcodes.IFNE, done));
        list.add(new VarInsnNode(Opcodes.ALOAD, 2));
        list.add(new FieldInsnNode(Opcodes.GETSTATIC, "java/util/Locale", "ROOT", "Ljava/util/Locale;"));
        list.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "toLowerCase",
                "(Ljava/util/Locale;)Ljava/lang/String;", false));
        list.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "trim",
                "()Ljava/lang/String;", false));
        list.add(new VarInsnNode(Opcodes.ASTORE, 3));
        list.add(new VarInsnNode(Opcodes.ALOAD, 3));
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "ru/rooyzee/elytrixquests/patch/KitClaimBridge", "isServiceWord",
                "(Ljava/lang/String;)Z", false));
        list.add(new JumpInsnNode(Opcodes.IFNE, done));
        list.add(new VarInsnNode(Opcodes.ALOAD, 1));
        list.add(new VarInsnNode(Opcodes.ALOAD, 3));
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "ru/rooyzee/elytrixquests/patch/KitClaimBridge", "isClaimed",
                "(Lorg/bukkit/entity/Player;Ljava/lang/String;)Z", false));
        list.add(new JumpInsnNode(Opcodes.IFEQ, done));
        list.add(new VarInsnNode(Opcodes.ALOAD, 0));
        list.add(new FieldInsnNode(Opcodes.GETFIELD,
                "ru/rooyzee/elytrixquests/quest/QuestManager", "plugin",
                "Lru/rooyzee/elytrixquests/Main;"));
        list.add(new VarInsnNode(Opcodes.ALOAD, 1));
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "ru/rooyzee/elytrixquests/patch/KitClaimBridge", "complete",
                "(Lru/rooyzee/elytrixquests/Main;Lorg/bukkit/entity/Player;)V", false));
        list.add(new FrameNode(Opcodes.F_FULL, 4, new Object[]{
                "ru/rooyzee/elytrixquests/quest/QuestManager", "org/bukkit/entity/Player",
                "java/lang/String", Opcodes.TOP}, 0, new Object[0]));
        list.add(done);
        list.add(new InsnNode(Opcodes.RETURN));
        kitClaimPatched = true;
    }

    private static byte[] patchQuestManager(byte[] data) {
        ClassNode node = read(data);
        for (MethodNode method : node.methods) {
            if (method.name.equals("handleKitClaim")) {
                replaceKitClaim(method);
                continue;
            }
            if (method.name.equals("getDonateKitsForPlayer")) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                if (method.localVariables != null) method.localVariables.clear();
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "ru/rooyzee/elytrixquests/patch/KitClaimBridge", "allKitNames",
                        "(Lorg/bukkit/entity/Player;)Ljava/util/List;", false));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                kitListPatched = true;
                continue;
            }
            if (method.name.equals("cache")) {
                AbstractInsnNode ret = null;
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn.getOpcode() == Opcodes.RETURN) ret = insn;
                }
                if (ret == null) throw new IllegalStateException("cache() has no RETURN");
                InsnList insert = new InsnList();
                insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
                insert.add(new FieldInsnNode(Opcodes.GETFIELD,
                        "ru/rooyzee/elytrixquests/quest/QuestManager", "plugin",
                        "Lru/rooyzee/elytrixquests/Main;"));
                insert.add(new VarInsnNode(Opcodes.ALOAD, 1));
                insert.add(new VarInsnNode(Opcodes.ALOAD, 2));
                insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "ru/rooyzee/elytrixquests/patch/OnlineCooldowns", "resume",
                        "(Lru/rooyzee/elytrixquests/Main;Ljava/util/UUID;Lru/rooyzee/elytrixquests/data/PlayerQuestData;)V", false));
                method.instructions.insertBefore(ret, insert);
                cooldownResumePatched = true;
                continue;
            }
            if (method.name.equals("claimReward")) {
                AbstractInsnNode ret = null;
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn.getOpcode() == Opcodes.RETURN) ret = insn;
                }
                if (ret == null) throw new IllegalStateException("claimReward() has no RETURN");
                InsnList insert = new InsnList();
                insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
                insert.add(new FieldInsnNode(Opcodes.GETFIELD,
                        "ru/rooyzee/elytrixquests/quest/QuestManager", "plugin",
                        "Lru/rooyzee/elytrixquests/Main;"));
                insert.add(new VarInsnNode(Opcodes.ALOAD, 1));
                insert.add(new VarInsnNode(Opcodes.ALOAD, 2));
                insert.add(new VarInsnNode(Opcodes.ALOAD, 3));
                insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "ru/rooyzee/elytrixquests/patch/OnlineCooldowns", "applyLevelCooldown",
                        "(Lru/rooyzee/elytrixquests/Main;Lorg/bukkit/entity/Player;Lru/rooyzee/elytrixquests/data/PlayerQuestData;Lru/rooyzee/elytrixquests/quest/QuestLevel;)V", false));
                method.instructions.insertBefore(ret, insert);
                levelCooldownPatched = true;
                continue;
            }
            if (!method.name.equals("handleCombatHit") && !method.name.equals("handleUniquePlayerKill")) {
                continue;
            }
            List<MethodInsnNode> calls = new ArrayList<>();
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.owner.equals("ru/rooyzee/elytrixquests/data/QuestEntry")
                        && call.name.equals("setProgress")) {
                    calls.add(call);
                }
            }
            if (calls.size() != 1) {
                throw new IllegalStateException(method.name + " setProgress count=" + calls.size());
            }
            MethodInsnNode call = calls.get(0);
            InsnList insert = new InsnList();
            // Stack before setProgress is [entry, newProgress]. Convert the value to
            // max(entry.progress, newProgress) so a restart cannot erase DB progress when
            // the in-memory unique-target set starts empty again.
            insert.add(new InsnNode(Opcodes.DUP2));
            insert.add(new InsnNode(Opcodes.POP));
            insert.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "ru/rooyzee/elytrixquests/data/QuestEntry", "getProgress", "()I", false));
            insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "java/lang/Math", "max", "(II)I", false));
            method.instructions.insertBefore(call, insert);
            uniqueProgressFixes++;
        }
        return write(node, data);
    }

    private static ClassNode read(byte[] data) {
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        return node;
    }

    private static byte[] write(ClassNode node, byte[] original) {
        ClassWriter writer = new ClassWriter(new ClassReader(original), ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}

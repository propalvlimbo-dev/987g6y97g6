import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class VerifyQuestPatch {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("usage: VerifyQuestPatch <patched.jar>");
        Map<String, byte[]> entries = new HashMap<>();
        try (JarFile jar = new JarFile(Paths.get(args[0]).toFile())) {
            Enumeration<JarEntry> en = jar.entries();
            while (en.hasMoreElements()) {
                JarEntry entry = en.nextElement();
                if (!entry.isDirectory()) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        entries.put(entry.getName(), in.readAllBytes());
                    }
                }
            }
        }

        String plugin = text(entries, "plugin.yml");
        require(plugin.contains("name: ElytrixQuests"), "plugin name changed");
        require(plugin.contains("main: ru.rooyzee.elytrixquests.Main"), "main class changed");
        require(plugin.contains("api-version: '1.21.4'"), "api-version is not 1.21.4");
        require(plugin.contains("version: '1.0.0-1.21.4-test1'"), "test version missing");

        String quests = text(entries, "quests.yml");
        require(quests.contains("elytrixitems give %player% shar1"), "uploaded shar1 reward missing");
        require(quests.contains("elytrixitems give %player% shar2"), "uploaded shar2 reward missing");
        require(quests.contains("elytrixitems give %player% shar3"), "uploaded shar3 reward missing");
        require(!quests.contains("shadowci give"), "old shadowci reward remains");
        require(!quests.contains("elytrixitem:ei give"), "old elytrixitem reward remains");
        require(!quests.contains("{Enchantments:"), "legacy enchantment NBT remains");
        require(!quests.contains("{Potion:"), "legacy potion NBT remains");
        require(quests.contains("minecraft:enchantments={levels:"), "1.21.4 enchantment component missing");
        require(quests.contains("minecraft:potion_contents={potion:"), "1.21.4 potion component missing");
        require(quests.contains("#- \"elytrixitems give %player% explosive_trap 6\""),
                "uploaded disabled explosive-trap reward was changed");

        String config = text(entries, "config.yml");
        require(config.contains("key: 'CHANGE_ME'"), "embedded auth key was not sanitized");

        ClassNode itemBuilder = node(entries, "ru/rooyzee/elytrixquests/util/ItemBuilder.class");
        require(countField(itemBuilder, "org/bukkit/enchantments/Enchantment", "DURABILITY") == 0,
                "removed Enchantment.DURABILITY still referenced");
        require(countField(itemBuilder, "org/bukkit/enchantments/Enchantment", "UNBREAKING") == 1,
                "Enchantment.UNBREAKING reference missing");

        ClassNode dao = node(entries, "ru/rooyzee/elytrixquests/database/PlayerDataDAO.class");
        require(countMethod(dao, "org/bukkit/scheduler/BukkitScheduler", "runTaskAsynchronously") == 0,
                "unordered async DAO writes remain");
        require(countMethod(dao, "org/bukkit/scheduler/BukkitScheduler", "runTask") == 3,
                "ordered DAO writes missing");

        ClassNode listener = node(entries, "ru/rooyzee/elytrixquests/listener/QuestTrackingListener.class");
        Set<String> monitored = Set.of(
                "onBlockBreak", "onBlockPlace", "onCraft", "onInventoryClick", "onSmelt",
                "onFish", "onEnchant", "onTame", "onBreed", "onShear", "onConsume",
                "onPickup", "onPotion");
        int monitoredCount = 0;
        for (MethodNode method : listener.methods) {
            if (monitored.contains(method.name)) {
                monitoredCount++;
                require(isMonitorIgnoreCancelled(method), method.name + " is not MONITOR/ignoreCancelled");
            }
        }
        require(monitoredCount == 13, "monitored handler count=" + monitoredCount);

        MethodNode craft = method(listener, "onCraft");
        require(countMethodCalls(craft, "incrementProgress") == 1, "onCraft still has generic sun-helmet increment");
        require(countField(craft, "ru/rooyzee/elytrixquests/quest/QuestType", "CRAFT_SUN_HELMET") == 0,
                "onCraft still references CRAFT_SUN_HELMET");
        MethodNode anvil = method(listener, "onSunHelmetAnvil");
        require(realInstructions(anvil).equals(List.of(Opcodes.RETURN)), "PrepareAnvil handler is not disabled");
        MethodNode chat = method(listener, "onChat");
        require(countMethod(chat, "ru/rooyzee/elytrixquests/patch/AsyncChatBridge", "handle") == 1,
                "async chat bridge call missing");
        require(entries.containsKey("ru/rooyzee/elytrixquests/patch/AsyncChatBridge.class"),
                "AsyncChatBridge class missing from JAR");

        ClassNode manager = node(entries, "ru/rooyzee/elytrixquests/quest/QuestManager.class");
        for (String name : List.of("handleCombatHit", "handleUniquePlayerKill")) {
            MethodNode method = method(manager, name);
            require(countMethod(method, "java/lang/Math", "max") == 1,
                    name + " does not preserve stored unique-target progress");
        }

        System.out.println("VerifyQuestPatch: all checks passed (" + entries.size() + " JAR entries)");
    }

    private static String text(Map<String, byte[]> entries, String name) {
        byte[] data = entries.get(name);
        require(data != null, "missing JAR entry " + name);
        return new String(data, StandardCharsets.UTF_8);
    }

    private static ClassNode node(Map<String, byte[]> entries, String name) {
        byte[] data = entries.get(name);
        require(data != null, "missing class " + name);
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        return node;
    }

    private static MethodNode method(ClassNode node, String name) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name)) return method;
        }
        throw new AssertionError("missing method " + name + " in " + node.name);
    }

    private static int countField(ClassNode node, String owner, String name) {
        int count = 0;
        for (MethodNode method : node.methods) count += countField(method, owner, name);
        return count;
    }

    private static int countField(MethodNode method, String owner, String name) {
        int count = 0;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof FieldInsnNode f && f.owner.equals(owner) && f.name.equals(name)) count++;
        }
        return count;
    }

    private static int countMethod(ClassNode node, String owner, String name) {
        int count = 0;
        for (MethodNode method : node.methods) count += countMethod(method, owner, name);
        return count;
    }

    private static int countMethod(MethodNode method, String owner, String name) {
        int count = 0;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode m && m.owner.equals(owner) && m.name.equals(name)) count++;
        }
        return count;
    }

    private static int countMethodCalls(MethodNode method, String name) {
        int count = 0;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode m && m.name.equals(name)) count++;
        }
        return count;
    }

    private static boolean isMonitorIgnoreCancelled(MethodNode method) {
        if (method.visibleAnnotations == null) return false;
        for (AnnotationNode annotation : method.visibleAnnotations) {
            if (!annotation.desc.equals("Lorg/bukkit/event/EventHandler;") || annotation.values == null) continue;
            boolean priority = false;
            boolean ignore = false;
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                Object key = annotation.values.get(i);
                Object value = annotation.values.get(i + 1);
                if ("priority".equals(key) && value instanceof String[] a
                        && a.length == 2 && a[0].equals("Lorg/bukkit/event/EventPriority;")
                        && a[1].equals("MONITOR")) {
                    priority = true;
                }
                if ("ignoreCancelled".equals(key) && Boolean.TRUE.equals(value)) {
                    ignore = true;
                }
            }
            return priority && ignore;
        }
        return false;
    }

    private static List<Integer> realInstructions(MethodNode method) {
        List<Integer> result = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (insn.getOpcode() >= 0) result.add(insn.getOpcode());
        }
        return result;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

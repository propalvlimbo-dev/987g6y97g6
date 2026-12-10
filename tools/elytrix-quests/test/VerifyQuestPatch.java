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
        require(plugin.contains("version: '1.0.0-1.21.4-test5'"), "test version missing");

        String quests = text(entries, "quests.yml");
        require(quests.contains("elytrixitems give %player% shar1"), "uploaded shar1 reward missing");
        require(quests.contains("elytrixitems give %player% shar2"), "uploaded shar2 reward missing");
        require(quests.contains("elytrixitems give %player% shar3"), "uploaded shar3 reward missing");
        require(!quests.contains("shadowci give"), "old shadowci reward remains");
        require(!quests.contains("elytrixitem:ei give"), "old elytrixitem reward remains");
        require(!quests.contains("{Enchantments:"), "legacy enchantment NBT remains");
        require(!quests.contains("{Potion:"), "legacy potion NBT remains");
        require(quests.contains("minecraft:enchantments={"), "enchantment component missing");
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


        require(!quests.contains("{levels:"), "broken 1.21.5+ enchantments wrapper remains");
        require(quests.contains("diamond_sword[minecraft:enchantments="), "L1Q2 sharpness sword missing");
        require(quests.contains("evault give %player% rusty 2"), "rusty key rewards missing");
        require(quests.contains("evault give %player% void 1"), "void key reward missing");
        require(quests.contains("elytrixitems give %player% totem3 1"), "totem3 reward missing");
        require(quests.contains("elytrixitems give %player% potion_voina 3"), "war potion reward missing");
        require(quests.contains("elytrixitems give %player% miner_aura 1"), "miner aura reward missing");
        require(quests.contains("creeper_spawn_egg 1"), "creeper egg reward missing");
        require(quests.contains("Новогодние квесты"), "new year level missing");
        require(quests.contains("type: KILL_PLAYER"), "plain kill-player quest missing");
        for (String helper : List.of("AsyncChatBridge", "KitClaimBridge", "AuctionSellBridge", "OnlineCooldowns", "NewYearBridge")) {
            require(entries.containsKey("ru/rooyzee/elytrixquests/patch/" + helper + ".class"),
                    helper + " class missing from JAR");
        }

        ClassNode manager2 = node(entries, "ru/rooyzee/elytrixquests/quest/QuestManager.class");
        MethodNode kitClaim = method(manager2, "handleKitClaim");
        require(countMethod(kitClaim, "ru/rooyzee/elytrixquests/patch/KitClaimBridge", "isClaimed") == 1,
                "handleKitClaim does not verify PlayerKits2 claim");
        require(countMethod(method(manager2, "getDonateKitsForPlayer"),
                "ru/rooyzee/elytrixquests/patch/KitClaimBridge", "allKitNames") == 1,
                "kit list is not sourced from PlayerKits2");
        require(countMethod(method(manager2, "cache"),
                "ru/rooyzee/elytrixquests/patch/OnlineCooldowns", "resume") == 1,
                "cooldown resume hook missing");
        require(countMethod(method(manager2, "claimReward"),
                "ru/rooyzee/elytrixquests/patch/OnlineCooldowns", "applyLevelCooldown") == 1,
                "15 minute level cooldown hook missing");
        ClassNode quit = node(entries, "ru/rooyzee/elytrixquests/listener/PlayerQuitListener.class");
        require(countMethod(method(quit, "onQuit"),
                "ru/rooyzee/elytrixquests/patch/OnlineCooldowns", "freeze") == 1,
                "cooldown freeze hook missing");
        ClassNode tracking = node(entries, "ru/rooyzee/elytrixquests/listener/QuestTrackingListener.class");
        require(countMethod(method(tracking, "onCommand"),
                "ru/rooyzee/elytrixquests/patch/AuctionSellBridge", "check") == 1,
                "BAuctionV2 sell bridge missing");
        ClassNode levelsMenu = node(entries, "ru/rooyzee/elytrixquests/gui/LevelsMenu.class");
        boolean newYearTexture = false;
        for (MethodNode m : levelsMenu.methods) {
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof LdcInsnNode ldc && String.valueOf(ldc.cst).contains("ZTQ2YWI3MjYxZGEzMTdiMTVj")) {
                    newYearTexture = true;
                }
            }
        }
        require(newYearTexture, "new year head texture missing");

        MethodNode quitMethod = method(quit, "onQuit");
        boolean interfaceUuidCall = false;
        for (AbstractInsnNode insn : quitMethod.instructions) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKEINTERFACE
                    && call.owner.equals("org/bukkit/entity/Player")
                    && call.name.equals("getUniqueId")) {
                interfaceUuidCall = true;
            }
        }
        require(interfaceUuidCall, "Player.getUniqueId must use INVOKEINTERFACE");
        verifyMethodInstructionKinds(entries);


        ClassNode tracking2 = node(entries, "ru/rooyzee/elytrixquests/listener/QuestTrackingListener.class");
        require(countMethod(method(tracking2, "onSnowballHit"),
                "ru/rooyzee/elytrixquests/patch/NewYearBridge", "onSnowballHit") == 1,
                "snowball handler missing");
        require(countMethod(method(tracking2, "onFireworkLaunch"),
                "ru/rooyzee/elytrixquests/patch/NewYearBridge", "onFireworkLaunch") == 1,
                "firework handler missing");
        require(countMethod(method(tracking2, "onChat"),
                "ru/rooyzee/elytrixquests/patch/NewYearBridge", "handleChat") == 1,
                "new year greeting hook missing");
        require(countMethod(method(tracking2, "onCommand"),
                "ru/rooyzee/elytrixquests/patch/NewYearBridge", "checkCommand") == 1,
                "new year gift hook missing");
        MethodNode unlock = method(manager2, "isLevelUnlocked");
        boolean nyUnlock = false;
        for (AbstractInsnNode insn : unlock.instructions) {
            if (insn instanceof IntInsnNode n && n.operand == 4) nyUnlock = true;
        }
        require(nyUnlock, "level 4 is not force-unlocked");
        require(quests.contains("Снежная перестрелка"), "NY quest 1 missing");
        require(quests.contains("С наступающим Новым Годом"), "NY quest 2 missing");
        require(quests.contains("material: SPRUCE_SAPLING"), "NY quest 3 missing");
        require(quests.contains("Праздничный салют"), "NY quest 4 missing");
        require(quests.contains("Праздничный подарок"), "NY quest 5 missing");

        System.out.println("VerifyQuestPatch: all checks passed (" + entries.size() + " JAR entries)");
    }

    private static void verifyMethodInstructionKinds(Map<String, byte[]> entries) {
        for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
            if (!entry.getKey().endsWith(".class")) continue;
            ClassNode node = node(entries, entry.getKey());
            for (MethodNode method : node.methods) {
                for (AbstractInsnNode insn : method.instructions) {
                    if (!(insn instanceof MethodInsnNode call)) continue;
                    int opcode = call.getOpcode();
                    if (opcode == Opcodes.INVOKEINTERFACE) {
                        require(call.itf, entry.getKey() + " " + method.name
                                + ": INVOKEINTERFACE without interface flag at " + call.owner + "." + call.name);
                    } else if (opcode == Opcodes.INVOKEVIRTUAL
                            || opcode == Opcodes.INVOKESPECIAL) {
                        // INVOKESTATIC may legally reference an interface
                        // static method (e.g. java/util/Set.of), so it is
                        // not checked here.
                        require(!call.itf, entry.getKey() + " " + method.name
                                + ": invoke opcode " + opcode + " has interface flag at "
                                + call.owner + "." + call.name);
                    }
                }
            }
        }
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

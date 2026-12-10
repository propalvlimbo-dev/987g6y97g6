package ru.rooyzee.elytrixquests.patch;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import ru.rooyzee.elytrixquests.Main;
import ru.rooyzee.elytrixquests.quest.QuestType;

/**
 * New Year level (level 4) mechanics that the base plugin cannot express:
 *  quest 1 - hit 10 different players with a snowball;
 *  quest 2 - write "С наступающим Новым Годом <ник>" to 5 different players;
 *  quest 4 - launch 32 fireworks in the "spawn" world;
 *  quest 5 - transfer 10 000 coins to 5 different players (/pay or /eco give).
 * Quest 3 (plant spruce saplings) uses the built-in PLACE_BLOCK tracking.
 * Unique targets are kept in memory, same as the base plugin's unique PvP
 * targets; a restart lets a player re-hit/re-greet the same target.
 * All four quests are declared as COMMAND_TRIGGER with an untypable trigger,
 * so progress only ever comes from this bridge.
 */
public final class NewYearBridge {
    public static final int LEVEL = 4;
    private static final double GIFT_AMOUNT = 10_000.0;

    private static final Map<UUID, Set<UUID>> SNOWBALL_HITS = new HashMap<>();
    private static final Map<UUID, Set<UUID>> GREETED = new HashMap<>();
    private static final Map<UUID, Set<UUID>> GIFTED = new HashMap<>();

    private NewYearBridge() {
    }

    private static boolean unique(Map<UUID, Set<UUID>> map, UUID who, UUID target) {
        return map.computeIfAbsent(who, k -> new HashSet<>()).add(target);
    }

    private static void progress(Main plugin, Player player, int questId) {
        plugin.getQuestManager().incrementProgress(player, QuestType.COMMAND_TRIGGER,
                quest -> quest.getLevelId() == LEVEL && quest.getId() == questId, 1);
    }

    public static void onSnowballHit(Main plugin, ProjectileHitEvent event) {
        try {
            if (plugin == null || event == null) {
                return;
            }
            Projectile projectile = event.getEntity();
            if (!(projectile instanceof Snowball snowball)) {
                return;
            }
            if (!(snowball.getShooter() instanceof Player shooter)) {
                return;
            }
            Entity hit = event.getHitEntity();
            if (!(hit instanceof Player victim)) {
                return;
            }
            if (victim.getUniqueId().equals(shooter.getUniqueId())) {
                return;
            }
            if (unique(SNOWBALL_HITS, shooter.getUniqueId(), victim.getUniqueId())) {
                progress(plugin, shooter, 1);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void onFireworkLaunch(Main plugin, ProjectileLaunchEvent event) {
        try {
            if (plugin == null || event == null) {
                return;
            }
            Projectile projectile = event.getEntity();
            if (!(projectile instanceof Firework)) {
                return;
            }
            if (!(projectile.getShooter() instanceof Player player)) {
                return;
            }
            if (projectile.getWorld() == null
                    || !"spawn".equalsIgnoreCase(projectile.getWorld().getName())) {
                return;
            }
            progress(plugin, player, 4);
        } catch (Throwable ignored) {
        }
    }

    public static void handleChat(Main plugin, Player player, String message) {
        if (plugin == null || player == null || message == null) {
            return;
        }
        Runnable task = () -> {
            try {
                String text = message.trim();
                String lower = text.toLowerCase(Locale.ROOT);
                String prefix = "с наступающим новым годом";
                if (!lower.startsWith(prefix)) {
                    return;
                }
                String rest = text.substring(prefix.length()).trim();
                if (rest.isEmpty()) {
                    return;
                }
                String nick = rest.split("\\s+")[0].replaceAll("[!.,:;]+$", "");
                if (nick.isEmpty() || nick.equalsIgnoreCase(player.getName())) {
                    return;
                }
                Player target = Bukkit.getPlayerExact(nick);
                if (target == null || !target.isOnline()) {
                    return;
                }
                if (unique(GREETED, player.getUniqueId(), target.getUniqueId())) {
                    progress(plugin, player, 2);
                }
            } catch (Throwable ignored) {
            }
        };
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    public static void checkCommand(Main plugin, PlayerCommandPreprocessEvent event) {
        try {
            if (plugin == null || event == null || event.getMessage() == null) {
                return;
            }
            String msg = event.getMessage().startsWith("/")
                    ? event.getMessage().substring(1).trim() : event.getMessage().trim();
            String[] parts = msg.split("\\s+");
            if (parts.length < 3) {
                return;
            }
            String label = parts[0].toLowerCase(Locale.ROOT);
            int colon = label.indexOf(':');
            if (colon >= 0) {
                label = label.substring(colon + 1);
            }
            boolean pay = label.equals("pay");
            boolean ecoGive = (label.equals("eco") || label.equals("economy"))
                    && parts[1].equalsIgnoreCase("give");
            if (!pay && !ecoGive) {
                return;
            }
            String targetName = pay ? parts[1] : parts[2];
            String amountText = pay ? parts[2] : (parts.length > 3 ? parts[3] : "");
            double amount;
            try {
                amount = Double.parseDouble(amountText.replace(",", "").replace(" ", ""));
            } catch (NumberFormatException e) {
                return;
            }
            if (amount < GIFT_AMOUNT) {
                return;
            }
            Player sender = event.getPlayer();
            if (sender == null) {
                return;
            }
            Player target = Bukkit.getPlayerExact(targetName);
            if (target == null || target.getUniqueId().equals(sender.getUniqueId())) {
                return;
            }
            if (!plugin.getVaultHook().isEnabled()) {
                return;
            }
            double senderBefore = plugin.getVaultHook().getBalance(sender);
            double targetBefore = plugin.getVaultHook().getBalance(target);
            UUID senderId = sender.getUniqueId();
            UUID targetId = target.getUniqueId();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                try {
                    if (!sender.isOnline() || GIFTED.getOrDefault(senderId, Set.of()).contains(targetId)) {
                        return;
                    }
                    // /pay takes money from the sender; /eco give creates it on
                    // the target. Accept only a real balance movement.
                    boolean moved = pay
                            ? plugin.getVaultHook().getBalance(sender) <= senderBefore - GIFT_AMOUNT + 0.01
                            : plugin.getVaultHook().getBalance(target) >= targetBefore + GIFT_AMOUNT - 0.01;
                    if (moved && unique(GIFTED, senderId, targetId)) {
                        progress(plugin, sender, 5);
                    }
                } catch (Throwable ignored) {
                }
            }, 40L);
        } catch (Throwable ignored) {
        }
    }
}

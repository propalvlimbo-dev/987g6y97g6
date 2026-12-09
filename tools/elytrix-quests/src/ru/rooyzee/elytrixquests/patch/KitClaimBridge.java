package ru.rooyzee.elytrixquests.patch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.entity.Player;
import ru.rooyzee.elytrixquests.Main;
import ru.rooyzee.elytrixquests.quest.QuestType;

/**
 * KIT_CLAIM integration with PlayerKits2 (Ajneb97): any kit counts, but only
 * when PlayerKits2 itself proves the claim (active cooldown or one-time flag).
 */
public final class KitClaimBridge {
    private static final String[] SERVICE_WORDS = {"claim", "get", "preview", "open", "list", "help", "gui"};

    private KitClaimBridge() {
    }

    public static boolean isServiceWord(String kit) {
        if (kit == null) {
            return true;
        }
        for (String word : SERVICE_WORDS) {
            if (word.equals(kit)) {
                return true;
            }
        }
        return false;
    }

    public static void complete(Main plugin, Player player) {
        plugin.getQuestManager().incrementProgress(player, QuestType.KIT_CLAIM, quest -> true, 1);
    }

    private static Object playerKitsPlugin() {
        try {
            Class<?> api = Class.forName("pk.ajneb97.api.PlayerKitsAPI");
            return api.getMethod("getPlugin").invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isClaimed(Player player, String kitName) {
        Object plugin = playerKitsPlugin();
        if (plugin == null || player == null || kitName == null) {
            return false;
        }
        try {
            Object kitsManager = plugin.getClass().getMethod("getKitsManager").invoke(plugin);
            Object kit = kitsManager.getClass().getMethod("getKitByName", String.class)
                    .invoke(kitsManager, kitName);
            if (kit == null) {
                return false;
            }
            try {
                Class<?> api = Class.forName("pk.ajneb97.api.PlayerKitsAPI");
                Object oneTime = api.getMethod("getOneTimeReady", Player.class, String.class)
                        .invoke(null, player, kitName);
                if ("yes".equals(oneTime)) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
            Object dataManager = plugin.getClass().getMethod("getPlayerDataManager").invoke(plugin);
            Object cooldown = dataManager.getClass().getMethod("getKitCooldown", Player.class, String.class)
                    .invoke(dataManager, player, kitName);
            if (!(cooldown instanceof Number)) {
                return false;
            }
            Object cooldownText = dataManager.getClass().getMethod("getKitCooldownString", long.class)
                    .invoke(dataManager, ((Number) cooldown).longValue());
            return cooldownText instanceof String && !((String) cooldownText).isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static List<String> allKitNames(Player player) {
        List<String> result = new ArrayList<>();
        Object plugin = playerKitsPlugin();
        if (plugin == null) {
            return result;
        }
        try {
            Object kitsManager = plugin.getClass().getMethod("getKitsManager").invoke(plugin);
            Object kits = kitsManager.getClass().getMethod("getKits").invoke(kitsManager);
            if (kits instanceof Iterable) {
                for (Object kit : (Iterable<?>) kits) {
                    Object name = kit.getClass().getMethod("getName").invoke(kit);
                    if (name instanceof String) {
                        result.add(((String) name).toLowerCase(Locale.ROOT));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return result;
    }
}

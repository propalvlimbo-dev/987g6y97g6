package ru.rooyzee.elytrixquests.patch;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.ItemStack;
import ru.rooyzee.elytrixquests.Main;
import ru.rooyzee.elytrixquests.quest.QuestType;

/**
 * BAuctionV2 (dev.by1337.auc) fires no Bukkit sell event, so AUCTION_SELL is
 * detected by watching a successful "/ah sell <price>": two seconds later the
 * sold material must actually be gone from the player's inventory. A failed
 * or refunded listing leaves the count unchanged and does not count.
 */
public final class AuctionSellBridge {
    private AuctionSellBridge() {
    }

    public static void check(Main plugin, PlayerCommandPreprocessEvent event) {
        try {
            String raw = event.getMessage();
            if (raw == null) {
                return;
            }
            String msg = raw.startsWith("/") ? raw.substring(1).trim() : raw.trim();
            if (msg.isEmpty()) {
                return;
            }
            String[] parts = msg.split("\\s+");
            if (parts.length < 3) {
                return;
            }
            String label = parts[0].toLowerCase(Locale.ROOT);
            int colon = label.indexOf(':');
            if (colon >= 0) {
                label = label.substring(colon + 1);
            }
            if (!label.equals("ah") && !label.equals("auc") && !label.equals("auction")
                    && !label.equals("bauction") && !label.equals("bauctionv2")) {
                return;
            }
            if (!parts[1].equalsIgnoreCase("sell") && !parts[1].equalsIgnoreCase("dsell")) {
                return;
            }
            try {
                if (Double.parseDouble(parts[2]) <= 0.0) {
                    return;
                }
            } catch (NumberFormatException e) {
                return;
            }
            Player player = event.getPlayer();
            if (player == null) {
                return;
            }
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand == null || hand.getType() == Material.AIR || hand.getAmount() <= 0) {
                return;
            }
            Material material = hand.getType();
            int before = count(player, material);
            if (before <= 0) {
                return;
            }
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline() && count(player, material) < before) {
                    plugin.getQuestManager().incrementProgress(
                            player, QuestType.AUCTION_SELL, quest -> true, 1);
                }
            }, 40L);
        } catch (Throwable ignored) {
        }
    }

    private static int count(Player player, Material material) {
        int total = 0;
        ItemStack[] contents = player.getInventory().getStorageContents();
        if (contents == null) {
            return 0;
        }
        for (ItemStack item : contents) {
            if (item != null && item.getType() == material) {
                total += item.getAmount();
            }
        }
        return total;
    }
}

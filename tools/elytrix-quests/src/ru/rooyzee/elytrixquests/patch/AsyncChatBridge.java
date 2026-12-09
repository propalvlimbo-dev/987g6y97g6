package ru.rooyzee.elytrixquests.patch;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.rooyzee.elytrixquests.Main;
import ru.rooyzee.elytrixquests.quest.QuestType;

/** Moves AsyncPlayerChatEvent quest tracking onto the server thread. */
public final class AsyncChatBridge {
    private AsyncChatBridge() {
    }

    public static void handle(Main plugin, Player player) {
        if (plugin == null || player == null) {
            return;
        }
        Runnable task = () -> plugin.getQuestManager().incrementProgress(
                player, QuestType.CHAT_MESSAGE, quest -> true, 1);
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }
}

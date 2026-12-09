package ru.rooyzee.elytrixquests.patch;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import ru.rooyzee.elytrixquests.Main;
import ru.rooyzee.elytrixquests.data.PlayerQuestData;
import ru.rooyzee.elytrixquests.data.QuestEntry;
import ru.rooyzee.elytrixquests.data.QuestStatus;
import ru.rooyzee.elytrixquests.quest.Quest;
import ru.rooyzee.elytrixquests.quest.QuestLevel;

/**
 * Quest cooldowns must burn down only while the player is online. On quit the
 * remaining milliseconds replace the wall-clock deadline in the same DB
 * column; on load they are turned back into a deadline. A stored value below
 * {@link #REMAINING_MARKER_MAX} is a frozen remainder, anything above is a
 * live epoch-millis deadline. Finishing a whole level also extends the last
 * quest's cooldown to 15 minutes, which is what gates the next level.
 */
public final class OnlineCooldowns {
    private static final long LEVEL_COOLDOWN_MS = 900_000L;
    private static final long REMAINING_MARKER_MAX = 1_000_000_000L;

    private OnlineCooldowns() {
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, Long> cooldowns(PlayerQuestData data) {
        try {
            Field field = PlayerQuestData.class.getDeclaredField("cooldowns");
            field.setAccessible(true);
            return (Map<Long, Long>) field.get(data);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, QuestEntry> entries(PlayerQuestData data) {
        try {
            Field field = PlayerQuestData.class.getDeclaredField("entries");
            field.setAccessible(true);
            return (Map<Long, QuestEntry>) field.get(data);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void save(Main plugin, UUID uuid, Map<Long, QuestEntry> entries,
                             long key, long cooldownUntil) {
        QuestEntry entry = entries == null ? null : entries.get(key);
        if (entry != null) {
            plugin.getDao().saveProgress(uuid, (int) (key / 1000L), (int) (key % 1000L),
                    entry.getStatus(), entry.getProgress(), cooldownUntil);
        }
    }

    public static void freeze(Main plugin, UUID uuid) {
        if (plugin == null || uuid == null) {
            return;
        }
        PlayerQuestData data = plugin.getQuestManager().getData(uuid);
        if (data == null) {
            return;
        }
        Map<Long, Long> cooldowns = cooldowns(data);
        if (cooldowns == null) {
            return;
        }
        Map<Long, QuestEntry> entries = entries(data);
        long now = System.currentTimeMillis();
        for (Map.Entry<Long, Long> e : new ArrayList<>(cooldowns.entrySet())) {
            long until = e.getValue() == null ? 0L : e.getValue();
            if (until <= now) {
                continue;
            }
            long remaining = until - now;
            long key = e.getKey();
            data.setCooldownUntil((int) (key / 1000L), (int) (key % 1000L), remaining);
            save(plugin, uuid, entries, key, remaining);
        }
    }

    public static void resume(Main plugin, UUID uuid, PlayerQuestData data) {
        if (plugin == null || uuid == null || data == null) {
            return;
        }
        Map<Long, Long> cooldowns = cooldowns(data);
        if (cooldowns == null) {
            return;
        }
        Map<Long, QuestEntry> entries = entries(data);
        long now = System.currentTimeMillis();
        for (Map.Entry<Long, Long> e : new ArrayList<>(cooldowns.entrySet())) {
            long value = e.getValue() == null ? 0L : e.getValue();
            if (value <= 0L || value >= REMAINING_MARKER_MAX) {
                continue;
            }
            long key = e.getKey();
            long until = now + value;
            data.setCooldownUntil((int) (key / 1000L), (int) (key % 1000L), until);
            save(plugin, uuid, entries, key, until);
        }
    }

    public static void applyLevelCooldown(Main plugin, Player player, PlayerQuestData data, QuestLevel level) {
        if (plugin == null || player == null || data == null || level == null) {
            return;
        }
        int lastQuestId = -1;
        for (Quest quest : level.getQuests().values()) {
            QuestEntry entry = data.getEntry(level.getId(), quest.getId());
            if (entry == null || entry.getStatus() != QuestStatus.CLAIMED) {
                return;
            }
            if (quest.getId() > lastQuestId) {
                lastQuestId = quest.getId();
            }
        }
        if (lastQuestId < 0) {
            return;
        }
        long until = System.currentTimeMillis() + LEVEL_COOLDOWN_MS;
        if (until <= data.getCooldownUntil(level.getId(), lastQuestId)) {
            return;
        }
        data.setCooldownUntil(level.getId(), lastQuestId, until);
        QuestEntry last = data.getEntry(level.getId(), lastQuestId);
        plugin.getDao().saveProgress(player.getUniqueId(), level.getId(), lastQuestId,
                last.getStatus(), last.getProgress(), until);
    }
}

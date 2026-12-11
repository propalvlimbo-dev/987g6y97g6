package ru.rooyzee.elytrixairdrop.patch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.Color;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import ru.rooyzee.elytrixairdrop.Main;
import ru.rooyzee.elytrixairdrop.utils.ColorUtil;

/**
 * Frozen Gift: once an hour a chest spawns inside a 3x3x3 packed-ice cube at
 * random coordinates. Players thaw it with flint-and-steel clicks (500 by
 * default); the ice then disappears and the chest keeps the shared airdrop
 * loot. Self-contained: no schematic, region or new Airdrop enum value.
 */
public final class FrozenGift implements Listener {
    private enum Phase { FROZEN, MELTING, OPEN }

    private final Main plugin;
    private BukkitTask task;
    private long nextSpawnAt;
    private Phase phase;
    private Location chestLoc;
    private final Map<Location, BlockData> originals = new HashMap<>();
    private final Set<Location> iceBlocks = new HashSet<>();
    private final Map<UUID, Long> lastClick = new HashMap<>();
    private int clicks;
    private int clicksNeeded;
    private long phaseEndsAt;
    private String hologram;
    private BossBar bar;
    private int lastShownRemaining = -1;
    private TextDisplay display;
    private String lastDisplayText;
    private int tickCounter;
    private final List<Location> meltQueue = new ArrayList<>();
    private int meltIndex;
    private long nextMeltAt;
    private Inventory lootInventory;
    private final Map<Integer, ItemStack> realLoot = new HashMap<>();
    private final Set<UUID> tookLoot = new HashSet<>();
    private final Set<UUID> lootedPlayers = new HashSet<>();
    private final Map<UUID, Long> frozenUntil = new HashMap<>();
    private final Map<UUID, Location> frozenAt = new HashMap<>();
    private static FrozenGift instance;

    private FrozenGift(Main plugin) { this.plugin = plugin; }

    public static void install(Main plugin) {
        FrozenGift gift = new FrozenGift(plugin);
        instance = gift;
        Bukkit.getPluginManager().registerEvents(gift, plugin);
        gift.nextSpawnAt = System.currentTimeMillis() + gift.intervalSeconds() * 1000L;
        gift.task = Bukkit.getScheduler().runTaskTimer(plugin, gift::tick, 5L, 5L);
        Bukkit.getScheduler().runTaskLater(plugin, gift::cleanupGhostDisplays, 60L);
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try { new FrozenPlaceholders().register(); } catch (Throwable ignored) { }
        }
    }

    /** PlaceholderAPI expansion: %frozengift_<key>%. */
    public static final class FrozenPlaceholders extends PlaceholderExpansion {
        @Override public String getIdentifier() { return "frozengift"; }
        @Override public String getAuthor() { return "elytrix"; }
        @Override public String getVersion() { return "1.0"; }
        @Override public boolean persist() { return true; }
        @Override public String onPlaceholderRequest(Player player, String params) {
            FrozenGift gift = instance;
            if (gift == null) return "";
            return gift.placeholder(params.toLowerCase());
        }
    }

    /** Removes leftover Frozen Gift TextDisplays from older builds (they were saved into the world). */
    private void cleanupGhostDisplays() {
        for (World world : Bukkit.getWorlds()) {
            if (world == null) continue;
            for (Entity entity : world.getEntitiesByClass(TextDisplay.class)) {
                if (entity == display) continue;
                try {
                    String text = ((TextDisplay) entity).getText();
                    if (text != null && text.contains("ЗАМОРОЖЕННЫЙ ПОДАРОК")) entity.remove();
                } catch (Throwable ignored) { }
            }
        }
    }

    /** Public info for the shared event hologram (read reflectively by DecentHolograms). */
    public static String[] eventInfo() {
        FrozenGift gift = instance;
        if (gift == null || gift.phase == null || gift.chestLoc == null) return null;
        String detail;
        switch (gift.phase) {
            case FROZEN -> detail = "&fРазморозка огнивом: &#F8BEFB" + gift.clicks + "/" + gift.clicksNeeded;
            case MELTING -> detail = "&bГлыба тает...";
            case OPEN -> detail = "&aСундук открыт";
            default -> detail = "&aИвент активен";
        }
        return new String[]{"Замороженный подарок", detail,
            String.valueOf(gift.chestLoc.getBlockX()), String.valueOf(gift.chestLoc.getBlockY()), String.valueOf(gift.chestLoc.getBlockZ())};
    }

    private String placeholder(String key) {
        long now = System.currentTimeMillis();
        boolean active = phase != null;
        switch (key) {
            case "active": return active ? "true" : "false";
            case "status":
                if (!active) return "&7Ожидается";
                if (phase == Phase.FROZEN) return "&#F8BEFBЗаморожен";
                if (phase == Phase.MELTING) return "&bТает";
                return "&aОткрыт";
            case "clicks": return String.valueOf(clicks);
            case "clicks_needed": return String.valueOf(clicksNeeded);
            case "clicks_left": return String.valueOf(Math.max(0, clicksNeeded - clicks));
            case "x": return active && chestLoc != null ? String.valueOf(chestLoc.getBlockX()) : "-";
            case "y": return active && chestLoc != null ? String.valueOf(chestLoc.getBlockY()) : "-";
            case "z": return active && chestLoc != null ? String.valueOf(chestLoc.getBlockZ()) : "-";
            case "world": return active && chestLoc != null && chestLoc.getWorld() != null ? chestLoc.getWorld().getName() : "-";
            case "location":
                return active && chestLoc != null ? "X: " + chestLoc.getBlockX() + "  Y: " + chestLoc.getBlockY() + "  Z: " + chestLoc.getBlockZ() : "—";
            case "time": {
                long target = active ? phaseEndsAt : nextSpawnAt;
                long seconds = Math.max(0, (target - now + 999) / 1000);
                return (seconds / 60) + "м " + (seconds % 60) + "с";
            }
            case "next": {
                if (active) return "идёт ивент";
                long seconds = Math.max(0, (nextSpawnAt - now + 999) / 1000);
                return (seconds / 60) + "м " + (seconds % 60) + "с";
            }
            default: return null;
        }
    }

    // ---------- config ----------
    private FileConfiguration cfg() { return plugin.getConfigManager().getConfig(); }
    private boolean enabled() { return cfg().getBoolean("frozen-gift.enabled", true); }
    private long intervalSeconds() { return Math.max(60, cfg().getInt("frozen-gift.interval-seconds", 3600)); }
    private int configuredClicks() { return Math.max(1, cfg().getInt("frozen-gift.clicks-needed", 250)); }
    private int frozenMinutes() { return Math.max(1, cfg().getInt("frozen-gift.duration-minutes", 5)); }
    private int openSeconds() {
        if (cfg().getInt("frozen-gift.open-seconds", -1) > 0) return Math.max(5, cfg().getInt("frozen-gift.open-seconds", 30));
        return Math.max(5, cfg().getInt("frozen-gift.open-minutes", 0) * 60 > 0 ? cfg().getInt("frozen-gift.open-minutes", 0) * 60 : 30);
    }
    private int regionRadius() { return Math.max(3, cfg().getInt("frozen-gift.region-radius", 15)); }
    private int minOnline() { return Math.max(0, cfg().getInt("frozen-gift.min-online", 3)); }

    // ---------- lifecycle ----------
    private void tick() {
        if (phase == Phase.MELTING) processMelt();
        enforceFrozenPlayers();
        if (++tickCounter % 4 != 0) return;
        long now = System.currentTimeMillis();
        if (phase == null) {
            if (enabled() && now >= nextSpawnAt) trySpawn(now, false);
            return;
        }
        updateBar();
        tickRegionEffects(now);
        if (phase != Phase.MELTING && now >= phaseEndsAt) finish(phase == Phase.FROZEN ? "frozen-timeout" : "open-timeout");
    }

    private void enforceFrozenPlayers() {
        if (frozenUntil.isEmpty() || chestLoc == null) return;
        long now = System.currentTimeMillis();
        frozenUntil.entrySet().removeIf(entry -> {
            Player player = playerById(entry.getKey());
            if (player == null || !player.isOnline() || player.isDead()) return true;
            if (now >= entry.getValue()) { player.setFreezeTicks(0); frozenAt.remove(entry.getKey()); return true; }
            Location anchor = frozenAt.get(entry.getKey());
            if (anchor != null && player.getLocation().distanceSquared(anchor) > 0.04) player.teleport(anchor);
            player.setFreezeTicks(50);
            return false;
        });
    }

    private Player playerById(UUID id) {
        for (Player player : Bukkit.getOnlinePlayers()) if (player.getUniqueId().equals(id)) return player;
        return null;
    }

    /** Action bar for the region + random short freezes while the gift is frozen. */
    private void tickRegionEffects(long now) {
        if (chestLoc == null || chestLoc.getWorld() == null) return;
        long seconds = Math.max(0, (phaseEndsAt - now + 999) / 1000);
        String time = (seconds / 60) + "м " + (seconds % 60) + "с";
        for (Player player : chestLoc.getWorld().getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR || player.isDead() || !inRegion(player.getLocation())) continue;
            if (phase == Phase.FROZEN || phase == Phase.MELTING) {
                sendActionBar(player, "&#F8BEFB🎁 Замороженный подарок &8│ &#F8BEFB" + clicks + "/" + clicksNeeded);
                if (phase == Phase.FROZEN && (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)) {
                    if (!frozenUntil.containsKey(player.getUniqueId()) && ThreadLocalRandom.current().nextInt(100) < 5) {
                        frozenUntil.put(player.getUniqueId(), now + 2000L);
                        frozenAt.put(player.getUniqueId(), player.getLocation().clone());
                        player.setFreezeTicks(60);
                        player.playSound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 0.7f, 0.7f);
                        sendActionBar(player, "&b❄ Мороз сковал вас на 2 секунды!");
                    }
                }
            } else {
                sendActionBar(player, "&#F8BEFB🎁 Замороженный подарок &8│ &aОткрыт &8│ &f" + time);
            }
        }
        frozenUntil.keySet().removeIf(id -> { Player p = playerById(id); return p == null || !inRegion(p.getLocation()); });
    }

    /** Returns null on success, otherwise a human-readable reason. */
    private String trySpawn(long now, boolean force) {
        if (!force && Bukkit.getOnlinePlayers().size() < minOnline()) { nextSpawnAt = now + 60_000L; return "мало онлайна"; }
        if (!force && plugin.getAirdropManager().getActive() != null) { nextSpawnAt = now + 60_000L; return "идёт аирдроп"; }
        String worldName = cfg().getString("frozen-gift.world", cfg().getString("world", "world"));
        World world = Bukkit.getWorld(worldName);
        if (world == null) world = Bukkit.getWorld("spawn");
        if (world == null) world = Bukkit.getWorld("world");
        if (world == null && !Bukkit.getWorlds().isEmpty()) world = Bukkit.getWorlds().get(0);
        if (world == null) { nextSpawnAt = now + 60_000L; return "мир \u00ab" + worldName + "\u00bb не найден на сервере"; }
        int minX = cfg().getInt("spawn.min-x", -1000), maxX = cfg().getInt("spawn.max-x", 1000);
        int minZ = cfg().getInt("spawn.min-z", -1000), maxZ = cfg().getInt("spawn.max-z", 1000);
        Location chest = findSpot(world, minX, maxX, minZ, maxZ);
        if (chest == null) chest = findSpotNearPlayers(world);
        if (chest == null) { nextSpawnAt = now + 60_000L; return "не нашлось свободной площадки 3x3x3 в мире " + world.getName() + " (диапазон spawn: " + minX + ".." + maxX + ")"; }
        placeCube(chest);
        clicks = 0;
        clicksNeeded = configuredClicks();
        phase = Phase.FROZEN;
        phaseEndsAt = now + frozenMinutes() * 60_000L;
        lastShownRemaining = -1;
        hologram = null;
        spawnDisplay(chest);
        plugin.getLogger().info("FrozenGift spawned at " + chest.getBlockX() + " " + chest.getBlockY() + " " + chest.getBlockZ()
            + " (clicks=" + clicksNeeded + ", thawMinutes=" + frozenMinutes() + ", openSeconds=" + openSeconds() + ", region=" + regionRadius() + ")");
        bar = Bukkit.createBossBar("", BarColor.BLUE, BarStyle.SOLID);
        updateBar();
        broadcast(List.of(
            "",
            "&f☁ &#F8BEFBᴇ&#F6BEFBʟ&#F3BEFBʏ&#F1BFFBᴛ&#EEBFFBʀ&#ECBFFBɪ&#E9BFFBx &7» &#F8BEFBЗамороженный подарок",
            "&#F8BEFB&l┃ &fКоординаты: &#F8BEFB" + chest.getBlockX() + ", " + chest.getBlockY() + ", " + chest.getBlockZ(),
            "&#F8BEFB&l┃ &fРазморозьте глыбу льда &#F8BEFBогнивом &f— кликов нужно: &#F8BEFB" + clicksNeeded,
            "&#F8BEFB&l┃ &fГлыба растает сама через: &#F8BEFB" + frozenMinutes() + " мин",
            ""));
        return null;
    }

    private Location findSpotNearPlayers(World world) {
        List<Player> players = new ArrayList<>(world.getPlayers());
        Collections.shuffle(players);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : players) {
            Location base = player.getLocation();
            for (int attempt = 0; attempt < 40; attempt++) {
                int x = base.getBlockX() + random.nextInt(-120, 121);
                int z = base.getBlockZ() + random.nextInt(-120, 121);
                Location spot = checkSpot(world, x, z);
                if (spot != null) return spot;
            }
        }
        return null;
    }

    private Location checkSpot(World world, int x, int z) {
        int y = world.getHighestBlockYAt(x, z);
        Block ground = world.getBlockAt(x, y, z);
        if (!ground.isSolid() || ground.getType() == Material.WATER || ground.getType() == Material.LAVA) return null;
        if (ground.getType().name().endsWith("_LEAVES")) return null;
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = 1; dy <= 3; dy++)
                for (int dz = -1; dz <= 1; dz++)
                    if (world.getBlockAt(x + dx, y + dy, z + dz).getType() != Material.AIR) return null;
        return new Location(world, x, y + 2, z);
    }

    private Location findSpot(World world, int minX, int maxX, int minZ, int maxZ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 150; attempt++) {
            Location spot = checkSpot(world, random.nextInt(minX, maxX + 1), random.nextInt(minZ, maxZ + 1));
            if (spot != null) return spot;
        }
        return null;
    }

    private void placeCube(Location chest) {
        chestLoc = chest.clone();
        World world = chest.getWorld();
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++) {
                    Block block = world.getBlockAt(chest.getBlockX() + dx, chest.getBlockY() + dy, chest.getBlockZ() + dz);
                    originals.put(block.getLocation(), block.getBlockData().clone());
                    if (dx == 0 && dy == 0 && dz == 0) block.setType(Material.CHEST);
                    else { block.setType(Material.PACKED_ICE); iceBlocks.add(block.getLocation()); }
                }
    }

    /** Starts the staged melt: the cube melts layer by layer over ~3 seconds. */
    private void melt() {
        phase = Phase.MELTING;
        meltQueue.clear();
        meltQueue.addAll(iceBlocks);
        meltQueue.sort((a, b) -> Integer.compare(b.getBlockY(), a.getBlockY()));
        meltIndex = 0;
        nextMeltAt = System.currentTimeMillis();
        updateDisplayText(String.join("\n",
            "&#F8BEFB&lЗАМОРОЖЕННЫЙ ПОДАРОК",
            "&bГлыба тает...",
            "&fСундук вот-вот откроется!"));
        if (chestLoc != null && chestLoc.getWorld() != null) {
            chestLoc.getWorld().playSound(chestLoc, Sound.BLOCK_GLASS_BREAK, 1.0f, 0.8f);
            chestLoc.getWorld().spawnParticle(Particle.SNOWFLAKE, chestLoc.clone().add(0.5, 1.5, 0.5), 80, 0.9, 0.9, 0.9);
        }
    }

    private void processMelt() {
        if (chestLoc == null || chestLoc.getWorld() == null) { finish("disable"); return; }
        long now = System.currentTimeMillis();
        if (now < nextMeltAt) return;
        nextMeltAt = now + 250L;
        World world = chestLoc.getWorld();
        int perStep = Math.max(2, (meltQueue.size() + 11) / 12);
        for (int i = 0; i < perStep && meltIndex < meltQueue.size(); i++, meltIndex++) {
            Location loc = meltQueue.get(meltIndex);
            Block block = world.getBlockAt(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            BlockData data = originals.get(loc);
            if (data != null) block.setBlockData(data); else block.setType(Material.AIR);
            Location effect = loc.clone().add(0.5, 0.5, 0.5);
            world.spawnParticle(Particle.SNOWFLAKE, effect, 8, 0.3, 0.3, 0.3);
            world.spawnParticle(Particle.DRIPPING_WATER, effect, 5, 0.3, 0.2, 0.3);
            world.spawnParticle(Particle.FLAME, effect, 2, 0.2, 0.2, 0.2);
        }
        world.playSound(chestLoc, Sound.BLOCK_LAVA_EXTINGUISH, 0.5f, 1.2f);
        if (meltIndex >= meltQueue.size()) {
            iceBlocks.clear();
            meltQueue.clear();
            completeMelt(world);
        }
    }

    private void completeMelt(World world) {
        createLootInventory(world);
        phase = Phase.OPEN;
        phaseEndsAt = System.currentTimeMillis() + openSeconds() * 1000L;
        updateDisplayText(String.join("\n",
            "&#F8BEFB&lЗАМОРОЖЕННЫЙ ПОДАРОК",
            "&aГлыба растаяла!",
            "&fКликните по сундуку — &#F8BEFBзабирайте подарок"));
        if (bar != null) bar.setProgress(1.0);
        world.playSound(chestLoc, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        world.spawnParticle(Particle.FIREWORK, chestLoc.clone().add(0.5, 1.5, 0.5), 60, 0.6, 0.6, 0.6);
        broadcast(List.of(
            "",
            "&f☁ &#F8BEFBᴇ&#F6BEFBʟ&#F3BEFBʏ&#F1BFFBᴛ&#EEBFFBʀ&#ECBFFBɪ&#E9BFFBx &7» &#F8BEFBПодарок разморожен!",
            "&#F8BEFB&l┃ &fКоординаты: &#F8BEFB" + chestLoc.getBlockX() + ", " + chestLoc.getBlockY() + ", " + chestLoc.getBlockZ(),
            "&#F8BEFB&l┃ &fСундук исчезнет через: &#F8BEFB" + openSeconds() + " сек",
            ""));
    }

    /** Peaceful-airdrop style chest: one shared GUI, all loot inside at once (no waves). */
    private void createLootInventory(World world) {
        lootInventory = Bukkit.createInventory(null, 54, ColorUtil.colorize("&#F8BEFBЗамороженный подарок"));
        int nearby = 0;
        for (Player player : world.getPlayers())
            if (player.getGameMode() != GameMode.SPECTATOR && player.getLocation().distanceSquared(chestLoc) <= 400.0) nearby++;
        int amount = nearby <= 3 ? 10 : nearby <= 6 ? 15 : 25;
        @SuppressWarnings("unchecked")
        List<ItemStack> loot = (List<ItemStack>) (List<?>) plugin.getAirdropManager().getLootFileService().rollRewards(nearby, amount);
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < lootInventory.getSize(); i++) slots.add(i);
        Collections.shuffle(slots);
        realLoot.clear();
        int index = 0;
        for (ItemStack item : loot) {
            if (item == null) continue;
            if (index < slots.size()) {
                int slot = slots.get(index++);
                realLoot.put(slot, item);
                lootInventory.setItem(slot, createMask());
            } else {
                int slot = firstFreeMaskSlot(slots, index);
                if (slot >= 0) { realLoot.put(slot, item); lootInventory.setItem(slot, createMask()); index++; }
            }
        }
    }

    private int firstFreeMaskSlot(List<Integer> slots, int from) {
        for (int i = from; i < slots.size(); i++) if (!realLoot.containsKey(slots.get(i))) return slots.get(i);
        return -1;
    }

    private ItemStack createMask() {
        ItemStack mask = new ItemStack(Material.BLACK_DYE);
        ItemMeta meta = mask.getItemMeta();
        if (meta != null) { meta.setDisplayName(ColorUtil.colorize("&#F8BEFB???")); mask.setItemMeta(meta); }
        return mask;
    }

    private void finish(String reason) {
        if (chestLoc != null && chestLoc.getWorld() != null) {
            World world = chestLoc.getWorld();
            List<Location> positions = new ArrayList<>(originals.keySet());
            for (Location loc : positions) {
                BlockData data = originals.get(loc);
                Block block = world.getBlockAt(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                boolean chestPos = loc.getBlockX() == chestLoc.getBlockX() && loc.getBlockY() == chestLoc.getBlockY() && loc.getBlockZ() == chestLoc.getBlockZ();
                if (block.getType() == Material.PACKED_ICE || block.getType() == Material.CHEST || chestPos) {
                    if (block.getState() instanceof Container container) container.getInventory().clear();
                    if (data != null) block.setBlockData(data); else block.setType(Material.AIR);
                }
            }
            if ("frozen-timeout".equals(reason)) broadcast(List.of(
                "",
                "&f☁ &#F8BEFBᴇ&#F6BEFBʟ&#F3BEFBʏ&#F1BFFBᴛ&#EEBFFBʀ&#ECBFFBɪ&#E9BFFBx &7» &#F8BEFBЗамороженный подарок исчез",
                "&#F8BEFB&l┃ &fГлыбу не успели разморозить: &#F8BEFB" + chestLoc.getBlockX() + ", " + chestLoc.getBlockY() + ", " + chestLoc.getBlockZ(),
                ""));
        }
        if (lootInventory != null) {
            for (HumanEntity viewer : new ArrayList<>(lootInventory.getViewers())) viewer.closeInventory();
            lootInventory = null;
        }
        tookLoot.clear();
        lootedPlayers.clear();
        realLoot.clear();
        cleanupState();
        nextSpawnAt = System.currentTimeMillis() + intervalSeconds() * 1000L;
    }

    private void cleanupState() {
        if (display != null) { display.remove(); display = null; }
        lastDisplayText = null;
        if (bar != null) { bar.removeAll(); bar = null; }
        phase = null;
        chestLoc = null;
        originals.clear();
        iceBlocks.clear();
        lastClick.clear();
        for (UUID id : new ArrayList<>(frozenUntil.keySet())) { Player p = playerById(id); if (p != null) p.setFreezeTicks(0); }
        frozenUntil.clear();
        frozenAt.clear();
        clicks = 0;
    }

    private List<String> frozenLines() {
        int remaining = Math.max(0, clicksNeeded - clicks);
        return List.of(
            "&#F8BEFB&lЗАМОРОЖЕННЫЙ ПОДАРОК",
            "&fРазморозьте глыбу &#F8BEFBогнивом",
            "&fОсталось кликов: &#F8BEFB" + remaining);
    }

    private void updateBar() {
        if (bar == null || chestLoc == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) bar.addPlayer(player);
        long seconds = Math.max(0, (phaseEndsAt - System.currentTimeMillis() + 999) / 1000);
        String time = (seconds / 60) + "м " + (seconds % 60) + "с";
        if (phase == Phase.MELTING) {
            bar.setTitle(ColorUtil.colorize("&#F8BEFBЗамороженный подарок &8│ &f" + chestLoc.getBlockX() + " " + chestLoc.getBlockY() + " " + chestLoc.getBlockZ()
                + " &8│ &bГлыба тает..."));
            bar.setProgress(1.0);
        } else if (phase == Phase.FROZEN) {
            int remaining = Math.max(0, clicksNeeded - clicks);
            bar.setTitle(ColorUtil.colorize("&#F8BEFBЗамороженный подарок &8│ &f" + chestLoc.getBlockX() + " " + chestLoc.getBlockY() + " " + chestLoc.getBlockZ()
                + " &8│ &fРазморозка: &#F8BEFB" + clicks + "/" + clicksNeeded + " &8│ &f" + time));
            bar.setProgress(clicksNeeded == 0 ? 0 : Math.min(1.0, (double) clicks / clicksNeeded));
            updateDisplayText(String.join("\n", frozenLines()));
        } else {
            bar.setTitle(ColorUtil.colorize("&#F8BEFBЗамороженный подарок &8│ &f" + chestLoc.getBlockX() + " " + chestLoc.getBlockY() + " " + chestLoc.getBlockZ()
                + " &8│ &aСундук открыт &8│ &f" + time));
        }
    }

    private void spawnDisplay(Location chest) {
        cleanupGhostDisplays();
        try {
            display = chest.getWorld().spawn(chest.clone().add(0.5, 2.4, 0.5), TextDisplay.class);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBackgroundColor(Color.fromARGB(0));
            display.setShadowed(false);
            display.setSeeThrough(false);
            display.setPersistent(false);
            lastDisplayText = null;
            updateDisplayText(String.join("\n", frozenLines()));
        } catch (Throwable t) {
            display = null;
        }
    }

    private void updateDisplayText(String raw) {
        if (display == null || chestLoc == null) return;
        if (!display.isValid()) { display = null; spawnDisplay(chestLoc); if (display == null) return; }
        String text = ColorUtil.colorize(raw);
        lastDisplayText = text;
        display.setText(text);
    }

    private boolean inRegion(Location location) {
        if (chestLoc == null || location == null || location.getWorld() != chestLoc.getWorld()) return false;
        double radius = regionRadius();
        return location.distanceSquared(chestLoc) <= radius * radius;
    }

    private void sendActionBar(Player player, String raw) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(ColorUtil.colorize(raw)));
    }

    private void broadcast(List<String> lines) {
        for (Player player : Bukkit.getOnlinePlayers())
            for (String line : lines) player.sendMessage(ColorUtil.colorize(line));
    }

    private boolean isOurBlock(Block block) {
        if (phase == null || block == null) return false;
        Location loc = block.getLocation();
        if (iceBlocks.contains(loc)) return true;
        return chestLoc != null && loc.getBlockX() == chestLoc.getBlockX() && loc.getBlockY() == chestLoc.getBlockY() && loc.getBlockZ() == chestLoc.getBlockZ()
            && loc.getWorld() == chestLoc.getWorld();
    }

    // ---------- thawing ----------
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (phase == null) return;
        Player actor = event.getPlayer();
        ItemStack inHand = actor.getInventory().getItemInMainHand();
        boolean fireItem = inHand != null && (inHand.getType() == Material.FLINT_AND_STEEL
            || inHand.getType() == Material.FIRE_CHARGE || inHand.getType() == Material.LAVA_BUCKET);
        if (event.getClickedBlock() == null) {
            if (fireItem && inRegion(actor.getLocation())) event.setCancelled(true);
            return;
        }
        Block block = event.getClickedBlock();
        if (fireItem && !iceBlocks.contains(block.getLocation()) && inRegion(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        if (!isOurBlock(block)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (phase == Phase.MELTING) {
            player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &bГлыба уже тает..."));
            return;
        }
        if (phase == Phase.OPEN) {
            if (block.getType() != Material.CHEST) return;
            if (lootedPlayers.contains(player.getUniqueId())) {
                player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &cВы уже забрали лут из этого подарка"));
                return;
            }
            if (lootInventory != null) {
                player.openInventory(lootInventory);
                player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.0f);
            }
            return;
        }
        if (block.getType() == Material.CHEST) {
            player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &fПодарок заморожен! Разморозьте глыбу &#F8BEFBогнивом &f— осталось кликов: &#F8BEFB" + Math.max(0, clicksNeeded - clicks)));
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType() != Material.FLINT_AND_STEEL) {
            player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &fГлыбу можно разморозить только &#F8BEFBогнивом &f(ПКМ по льду)"));
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastClick.get(player.getUniqueId());
        if (last != null && now - last < 250L) return;
        lastClick.put(player.getUniqueId(), now);
        clicks++;
        damageFlint(player, hand);
        Location effect = block.getLocation().add(0.5, 0.7, 0.5);
        block.getWorld().spawnParticle(Particle.FLAME, effect, 6, 0.25, 0.25, 0.25);
        block.getWorld().spawnParticle(Particle.SNOWFLAKE, effect, 4, 0.3, 0.3, 0.3);
        player.playSound(block.getLocation(), Sound.ITEM_FLINTANDSTEEL_USE, 0.6f, 1.2f);
        updateDisplayText(String.join("\n", frozenLines()));
        if (clicks >= clicksNeeded) melt();
    }

    private void damageFlint(Player player, ItemStack hand) {
        ItemMeta meta = hand.getItemMeta();
        if (!(meta instanceof Damageable damageable)) return;
        int damage = damageable.getDamage() + 1;
        if (damage >= hand.getType().getMaxDurability()) {
            player.getInventory().setItemInMainHand(null);
            player.playSound(player.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 0.7f, 0.8f);
            player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &cВаше огниво сломалось от разморозки!"));
            return;
        }
        damageable.setDamage(damage);
        hand.setItemMeta(damageable);
    }

    // ---------- peaceful-style chest GUI ----------
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLootClick(InventoryClickEvent event) {
        if (lootInventory == null || event.getView() == null || event.getView().getTopInventory() != lootInventory) return;
        Inventory clicked = event.getClickedInventory();
        if (clicked == lootInventory) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player)) return;
            // find clicked slot by scanning for the current item position is not exposed; use view slot via raw comparison
            Integer slot = clickedSlot(event);
            if (slot != null && realLoot.containsKey(slot)) {
                ItemStack real = realLoot.remove(slot);
                lootInventory.setItem(slot, null);
                tookLoot.add(player.getUniqueId());
                Map<Integer, ItemStack> leftovers = player.getInventory().addItem(real);
                for (ItemStack left : leftovers.values()) player.getWorld().dropItemNaturally(player.getLocation(), left);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.0f);
            }
        } else if (event.getAction() != null && event.getAction().name().equals("MOVE_TO_OTHER_INVENTORY")) {
            event.setCancelled(true);
        }
    }

    private Integer clickedSlot(InventoryClickEvent event) {
        try {
            Object value = event.getClass().getMethod("getSlot").invoke(event);
            return value instanceof Integer slot ? slot : null;
        } catch (Throwable ignored) { return null; }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLootDrag(InventoryDragEvent event) {
        if (lootInventory == null || event.getView() == null || event.getView().getTopInventory() != lootInventory) return;
        int topSize = lootInventory.getSize();
        if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) event.setCancelled(true);
    }

    @EventHandler
    public void onLootClose(InventoryCloseEvent event) {
        if (lootInventory == null || event.getInventory() != lootInventory) return;
        if (event.getPlayer() instanceof Player player && tookLoot.remove(player.getUniqueId())) lootedPlayers.add(player.getUniqueId());
    }

    // ---------- protection ----------
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreak(BlockBreakEvent event) {
        if (phase == null) return;
        if (isOurBlock(event.getBlock())) { event.setCancelled(true); return; }
        if (inRegion(event.getBlock().getLocation()) && !event.getPlayer().hasPermission("elytrixairdrop.admin")) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlace(BlockPlaceEvent event) {
        if (phase == null) return;
        if (inRegion(event.getBlock().getLocation()) && !event.getPlayer().hasPermission("elytrixairdrop.admin")) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBurn(BlockBurnEvent event) { if (phase != null && (isOurBlock(event.getBlock()) || inRegion(event.getBlock().getLocation()))) event.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onIgnite(BlockIgniteEvent event) { if (phase != null && (isOurBlock(event.getBlock()) || inRegion(event.getBlock().getLocation()))) event.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpread(BlockSpreadEvent event) {
        if (phase == null) return;
        Material source = event.getSource().getType();
        if ((source == Material.FIRE || source == Material.SOUL_FIRE) && inRegion(event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFade(BlockFadeEvent event) { if (isOurBlock(event.getBlock())) event.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityExplode(EntityExplodeEvent event) { event.blockList().removeIf(this::isOurBlock); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockExplode(BlockExplodeEvent event) { event.blockList().removeIf(this::isOurBlock); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (isOurBlock(event.getBlock()) || event.getBlocks().stream().anyMatch(this::isOurBlock)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (isOurBlock(event.getBlock()) || event.getBlocks().stream().anyMatch(this::isOurBlock)) event.setCancelled(true);
    }

    // ---------- manual controls: /frozengift start|stop|tp, /ea start frozen ----------
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage().trim();
        String[] parts = message.split("\\s+");
        if (parts.length == 0) return;
        String root = parts[0].toLowerCase();
        boolean frozenCommand = root.equals("/frozengift");
        boolean airdropStart = (root.equals("/ea") || root.equals("/elytrixairdrop")) && parts.length >= 3
            && parts[1].equalsIgnoreCase("start") && parts[2].equalsIgnoreCase("frozen");
        if (!frozenCommand && !airdropStart) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        String action = airdropStart ? "start" : parts.length >= 2 ? parts[1].toLowerCase() : "start";
        runCommand(player, player.hasPermission("elytrixairdrop.admin"), action);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onServerCommand(ServerCommandEvent event) {
        String[] parts = event.getCommand().trim().split("\\s+");
        if (parts.length == 0 || !parts[0].equalsIgnoreCase("frozengift")) return;
        event.setCancelled(true);
        runCommand(null, true, parts.length >= 2 ? parts[1].toLowerCase() : "start");
    }

    private void runCommand(Player player, boolean admin, String action) {
        if (!admin) { if (player != null) player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &cНет прав")); return; }
        switch (action) {
            case "start" -> {
                if (phase != null) { if (player != null) player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &cЗамороженный подарок уже активен")); }
                else { nextSpawnAt = 0L; String error = trySpawn(System.currentTimeMillis(), true);
                    if (player != null) player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» " + (error == null ? "&aЗамороженный подарок запущен" : "&cНе удалось запустить: " + error))); }
            }
            case "stop" -> { if (phase != null) finish("manual"); if (player != null) player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &aЗамороженный подарок завершён")); }
            case "tp" -> { if (player != null && chestLoc != null) player.teleport(chestLoc.clone().add(2.5, 1.0, 2.5)); }
            default -> { if (player != null) player.sendMessage(ColorUtil.colorize("&f☁ &#F8BEFBᴇʟʏᴛʀɪx &7» &f/frozengift start|stop|tp")); }
        }
    }

    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() != plugin) return;
        try { if (task != null) task.cancel(); } catch (Throwable ignored) { }
        try { if (display != null) display.remove(); } catch (Throwable ignored) { }
        display = null;
        try { if (bar != null) bar.removeAll(); } catch (Throwable ignored) { }
        bar = null;
        try { if (phase != null) finish("disable"); } catch (Throwable ignored) { }
    }
}

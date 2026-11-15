package me.gosdev.interlive.diamondsearch;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.GUI.Menus;
import me.gosdev.chatpointsttv.Modes.Mode;
import net.md_5.bungee.api.ChatColor;

/**
 * Diamond Search: the streamer sets a goal of diamonds to find. A boss bar shows the progress and the wins (every time the
 * goal is completed the wins go up, and they are reset when the module stops). While the module is on the streamer is in
 * adventure mode with infinite night vision and an unbreakable pickaxe, mines instantly, breaking a 3x3 area (the ores are
 * never part of the area: they are mined one by one), and nothing drops any items.
 * The viewers can add or remove progress and turn the blocks the streamer is looking at into a diamond vein
 * (actions "progress" and "vein").
 */
public class DiamondSearchMode extends Mode implements Listener {
    private static class Session {
        private int goal;
        private int current;
        private int wins;
        private boolean completed;
        private final BossBar bar;
        private GameMode previousMode;
        private boolean adventure;
        /** Item the pickaxe replaced in the hotbar (given back when the module stops). */
        private ItemStack displaced;
        private int displacedSlot = -1;
        /** Diamond ores the streamer placed themselves: mining them doesn't count. */
        private final Set<String> placed = new HashSet<>();

        private Session(int goal, BossBar bar) {
            this.goal = goal;
            this.bar = bar;
        }
    }

    private static final String PICKAXE_MARK = ChatColor.DARK_GRAY + "Interlive - Diamond Search";
    private static final List<String> DEFAULT_CAN_BREAK = Arrays.asList("#minecraft:mineable/pickaxe", "#minecraft:mineable/shovel", "#minecraft:mineable/axe");

    private static final List<String> DEFAULT_REPLACEABLE = Arrays.asList(
        "STONE", "GRANITE", "DIORITE", "ANDESITE", "DEEPSLATE", "TUFF", "CALCITE", "DIRT", "COARSE_DIRT", "PODZOL", "GRASS_BLOCK",
        "GRAVEL", "SAND", "RED_SAND", "SANDSTONE", "RED_SANDSTONE", "COBBLESTONE", "MOSSY_COBBLESTONE", "COBBLED_DEEPSLATE",
        "NETHERRACK", "BASALT", "BLACKSTONE", "END_STONE", "TERRACOTTA", "CLAY", "COAL_ORE", "IRON_ORE", "COPPER_ORE", "GOLD_ORE",
        "REDSTONE_ORE", "LAPIS_ORE", "EMERALD_ORE", "DEEPSLATE_COAL_ORE", "DEEPSLATE_IRON_ORE", "DEEPSLATE_COPPER_ORE",
        "DEEPSLATE_GOLD_ORE", "DEEPSLATE_REDSTONE_ORE", "DEEPSLATE_LAPIS_ORE", "DEEPSLATE_EMERALD_ORE");

    private final Plugin owner;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pendingGoals = new ConcurrentHashMap<>();
    /** Streamers whose area is being broken right now: the block events we fire ourselves must not trigger the area again. */
    private final Set<UUID> areaGuard = ConcurrentHashMap.newKeySet();
    private FileConfiguration config;

    public DiamondSearchMode(Plugin owner) {
        this.owner = owner;
        this.config = loadConfig(owner);
    }

    @Override
    public void reload() {
        config = loadConfig(owner);
    }

    @Override
    public String getId() {
        return "diamondsearch";
    }

    @Override
    public String getName() {
        return "Diamond Search";
    }

    @Override
    public String getDescription() {
        return "Find a number of diamonds. The viewers can help or get in the way.";
    }

    @Override
    public Material getIcon() {
        return Material.DIAMOND_PICKAXE;
    }

    // ------------------------------------------------------------------------------------------
    //  State
    // ------------------------------------------------------------------------------------------

    @Override
    public boolean isActive(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    @Override
    public List<String> getActiveStreamers() {
        List<String> names = new ArrayList<>();
        for (UUID id : sessions.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) names.add(player.getName());
        }
        return names;
    }

    public int getDefaultGoal() {
        return clampGoal(config.getInt("GOAL", 10));
    }

    private int clampGoal(int goal) {
        return Math.max(Math.max(1, config.getInt("MIN_GOAL", 1)), Math.min(config.getInt("MAX_GOAL", 1000), goal));
    }

    /** The goal of the streamer: the one being played, or the one chosen for the next start. */
    public int getGoal(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session != null) return session.goal;
        return pendingGoals.getOrDefault(player.getUniqueId(), getDefaultGoal());
    }

    public int getProgress(Player player) {
        Session session = sessions.get(player.getUniqueId());
        return session != null ? session.current : 0;
    }

    public void setGoal(Player player, int goal) {
        int clamped = clampGoal(goal);
        Session session = sessions.get(player.getUniqueId());
        if (session != null) {
            session.goal = clamped;
            if (!session.completed) checkCompletion(player, session);
        } else {
            pendingGoals.put(player.getUniqueId(), clamped);
        }
    }

    public int getWins(Player player) {
        Session session = sessions.get(player.getUniqueId());
        return session != null ? session.wins : 0;
    }

    /**
     * Starts the module for a streamer: adventure mode, night vision, an unbreakable pickaxe and the boss bar.
     * Must be called from the main thread.
     */
    public void start(Player player) {
        if (isActive(player)) return;

        Session session = new Session(getGoal(player), Bukkit.createBossBar("", parseColor("BOSSBAR_COLOR", BarColor.BLUE), parseStyle()));
        session.previousMode = player.getGameMode();
        session.bar.addPlayer(player);
        sessions.put(player.getUniqueId(), session);

        // The pickaxe. In adventure mode it can only break blocks if it carries "can break" data.
        boolean[] canBreak = {false};
        if (config.getBoolean("GIVE_PICKAXE", true)) {
            attempt(player, "give the pickaxe", () -> {
                ItemStack pickaxe = createPickaxe();
                if (config.getBoolean("ADVENTURE_MODE", true)) {
                    ItemStack withData = addCanBreak(pickaxe);
                    if (withData != null) {
                        pickaxe = withData;
                        canBreak[0] = true;
                    } else {
                        player.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + "This server version doesn't allow giving the pickaxe permission to break blocks in adventure mode, so you stay in your game mode.");
                        owner.getLogger().warning("Couldn't add \"can break\" data to the pickaxe (server " + Bukkit.getBukkitVersion() + "). Adventure mode isn't used.");
                    }
                }
                givePickaxe(player, session, pickaxe);
            });
        }

        if (canBreak[0]) {
            attempt(player, "switch to adventure mode", () -> {
                player.setGameMode(GameMode.ADVENTURE);
                session.adventure = true;
            });
        }
        if (config.getBoolean("NIGHT_VISION", true)) {
            attempt(player, "apply night vision", () -> player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false)));
        }

        attempt(player, "update the boss bar", () -> updateBar(player, session));
        player.sendMessage(ChatPointsTTV.msgPrefix + "Diamond Search started! Goal: " + ChatColor.AQUA + session.goal + " diamonds" + ChatColor.WHITE + ".");
    }

    /** Runs a step of the module. If it fails, the error goes to the console and to the streamer, and the other steps still run. */
    private void attempt(Player player, String what, Runnable step) {
        try {
            step.run();
        } catch (Throwable t) {
            owner.getLogger().log(Level.WARNING, "Couldn't " + what + " for " + player.getName(), t);
            player.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + "Couldn't " + what + ". The details are in the server console.");
        }
    }

    @Override
    public void stop(Player player) {
        Session session = sessions.remove(player.getUniqueId());
        if (session == null) return;

        cleanup(player, session);
        if (player.isOnline()) player.sendMessage(ChatPointsTTV.msgPrefix + "Diamond Search stopped. Wins this time: " + ChatColor.GOLD + session.wins + ChatColor.WHITE + ".");
    }

    @Override
    public void stopAll() {
        for (Map.Entry<UUID, Session> entry : new ArrayList<>(sessions.entrySet())) {
            sessions.remove(entry.getKey());
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) cleanup(player, entry.getValue());
            else entry.getValue().bar.removeAll();
        }
    }

    /** Takes back everything the module gave the streamer. The wins are gone with the session. */
    private void cleanup(Player player, Session session) {
        try {
            session.bar.removeAll();
        } catch (Throwable t) {
            owner.getLogger().log(Level.WARNING, "Couldn't remove the boss bar of " + player.getName(), t);
        }
        if (!player.isOnline()) return;

        attempt(player, "take the pickaxe back", () -> {
            removePickaxes(player);
            if (session.displaced != null && session.displacedSlot >= 0) player.getInventory().setItem(session.displacedSlot, session.displaced);
        });
        attempt(player, "remove night vision", () -> player.removePotionEffect(PotionEffectType.NIGHT_VISION));
        if (session.adventure && session.previousMode != null) {
            attempt(player, "restore your game mode", () -> player.setGameMode(session.previousMode));
        }
    }

    public void reset(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null || session.completed) return;
        session.current = 0;
        updateBar(player, session);
    }

    /** Adds (or removes, if negative) progress. Must be called from the main thread. */
    private void adjust(Player player, int amount) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null || session.completed) return; // The next round hasn't started yet

        session.current = Math.max(0, session.current + amount);
        checkCompletion(player, session);
    }

    private void checkCompletion(Player player, Session session) {
        if (!session.completed && session.current >= session.goal) complete(player, session);
        else updateBar(player, session);
    }

    /** The goal was reached: one more win, a title, the reward commands and (by default) a new round. */
    private void complete(Player player, Session session) {
        session.completed = true;
        session.wins++;
        updateBar(player, session);

        player.sendTitle(color(replace(config.getString("COMPLETE_TITLE", "&aGoal reached!"), player, session)),
            color(replace(config.getString("COMPLETE_SUBTITLE", "&f{GOAL} diamonds found - Wins: {WINS}"), player, session)), 10, 70, 20);

        for (String command : config.getStringList("COMPLETE_COMMANDS")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), replace(command, player, session).replace("/", ""));
        }

        if (config.getBoolean("STOP_ON_COMPLETE", false)) {
            Bukkit.getScheduler().runTaskLater(owner, () -> {
                if (sessions.get(player.getUniqueId()) == session) stop(player);
            }, 20L * Math.max(0, config.getInt("STOP_DELAY", 10)));
        } else {
            Bukkit.getScheduler().runTaskLater(owner, () -> { // New round: the progress starts again, the wins stay
                if (sessions.get(player.getUniqueId()) != session) return;
                session.current = 0;
                session.completed = false;
                updateBar(player, session);
            }, 20L * Math.max(0, config.getInt("NEXT_ROUND_DELAY", 5)));
        }
    }

    // ------------------------------------------------------------------------------------------
    //  The pickaxe
    // ------------------------------------------------------------------------------------------

    private ItemStack createPickaxe() {
        Material material = Material.matchMaterial(config.getString("PICKAXE_MATERIAL", "DIAMOND_PICKAXE"));
        ItemStack item = new ItemStack(material != null ? material : Material.DIAMOND_PICKAXE);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(config.getString("PICKAXE_NAME", "&bDiamond Search Pickaxe")));
            meta.setLore(Arrays.asList(PICKAXE_MARK));
            meta.setUnbreakable(true);
            try {
                meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
            } catch (Throwable ignored) {
                // Only hides the "Unbreakable" line
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Gives the item "can break" data (what lets a player in adventure mode break blocks), using the format of the server version.
     * Returns null if the version doesn't accept any of the formats.
     */
    private ItemStack addCanBreak(ItemStack base) {
        List<String> blocks = config.isList("PICKAXE_CAN_BREAK") ? config.getStringList("PICKAXE_CAN_BREAK") : DEFAULT_CAN_BREAK;
        if (blocks.isEmpty()) return null;

        String predicates = blocks.stream().map(block -> "{blocks:\"" + block + "\"}").collect(Collectors.joining(","));
        String ids = blocks.stream().map(block -> "\"" + block + "\"").collect(Collectors.joining(","));
        String[] attempts = {
            "[can_break=[" + predicates + "]]", // Minecraft 1.21.5 and newer
            "[can_break={predicates:[" + predicates + "],show_in_tooltip:false}]", // 1.20.5 to 1.21.4
            "{CanDestroy:[" + ids + "]}" // Older versions
        };

        Throwable firstError = null;
        for (int i = 0; i < attempts.length; i++) {
            try {
                ItemStack modified = Bukkit.getUnsafe().modifyItemStack(base.clone(), attempts[i]);
                if (modified != null && !modified.isSimilar(base)) { // If nothing changed, the format wasn't accepted
                    owner.getLogger().info("The pickaxe got its \"can break\" data with format " + (i + 1) + " of " + attempts.length + ".");
                    return modified;
                }
            } catch (Exception | LinkageError e) {
                if (firstError == null) firstError = e;
            }
        }
        if (firstError != null) owner.getLogger().log(Level.WARNING, "None of the \"can break\" formats worked on " + Bukkit.getBukkitVersion(), firstError);
        return null;
    }

    private void givePickaxe(Player player, Session session, ItemStack pickaxe) {
        PlayerInventory inventory = player.getInventory();

        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (inventory.getItem(i) == null) {
                slot = i;
                break;
            }
        }
        if (slot == -1) { // Full hotbar: the pickaxe takes the slot in the hand, and the item comes back later
            slot = inventory.getHeldItemSlot();
            session.displaced = inventory.getItem(slot);
            session.displacedSlot = slot;
        }

        inventory.setItem(slot, pickaxe);
        inventory.setHeldItemSlot(slot);
    }

    private boolean isPickaxe(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasLore() && meta.getLore().contains(PICKAXE_MARK);
    }

    private void removePickaxes(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            if (isPickaxe(inventory.getItem(i))) inventory.setItem(i, null);
        }
        if (isPickaxe(player.getItemOnCursor())) player.setItemOnCursor(null);
    }

    // ------------------------------------------------------------------------------------------
    //  Boss bar
    // ------------------------------------------------------------------------------------------

    private void updateBar(Player player, Session session) {
        String key = session.completed ? "BOSSBAR_COMPLETE_TITLE" : "BOSSBAR_TITLE";
        String def = session.completed ? "&aDiamond Search - goal reached! &f{CURRENT}&7/&f{GOAL} &8| &6Wins: &f{WINS}" : "&bDiamond Search &7- &f{CURRENT}&7/&f{GOAL} &8| &6Wins: &f{WINS}";
        session.bar.setTitle(color(replace(config.getString(key, def), player, session)));
        session.bar.setColor(session.completed ? parseColor("BOSSBAR_COMPLETE_COLOR", BarColor.GREEN) : parseColor("BOSSBAR_COLOR", BarColor.BLUE));
        session.bar.setProgress(Math.max(0.0, Math.min(1.0, (double) session.current / Math.max(1, session.goal))));
    }

    private String replace(String text, Player player, Session session) {
        return text.replace("{CURRENT}", String.valueOf(session.current))
            .replace("{GOAL}", String.valueOf(session.goal))
            .replace("{WINS}", String.valueOf(session.wins))
            .replace("{streamer}", player.getName())
            .replace("{STREAMER}", player.getName());
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private BarColor parseColor(String key, BarColor def) {
        try {
            return BarColor.valueOf(config.getString(key, def.name()).toUpperCase());
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    private BarStyle parseStyle() {
        try {
            return BarStyle.valueOf(config.getString("BOSSBAR_STYLE", "SOLID").toUpperCase());
        } catch (IllegalArgumentException e) {
            return BarStyle.SOLID;
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Actions from the events: MODE diamondsearch progress +3 | MODE diamondsearch vein [blocks]
    // ------------------------------------------------------------------------------------------

    @Override
    public String onAction(Player player, String action, String[] args) {
        switch (action.toLowerCase()) {
            case "progress": {
                if (args.length < 1) return "\"progress\" needs an amount, like +3 or -2.";
                Integer amount = parseInt(args[0]);
                if (amount == null) return "Invalid amount \"" + args[0] + "\".";
                Bukkit.getScheduler().runTask(owner, () -> adjust(player, amount));
                return null;
            }
            case "vein": {
                Integer size = args.length >= 1 ? parseInt(args[0]) : Integer.valueOf(config.getInt("VEIN_SIZE", 6));
                if (size == null || size < 1) return "Invalid vein size.";
                int finalSize = Math.min(size, 64);
                Bukkit.getScheduler().runTask(owner, () -> makeVein(player, finalSize));
                return null;
            }
            default:
                return "Unknown action \"" + action + "\". Use \"progress\" or \"vein\".";
        }
    }

    private Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.startsWith("+") ? text.substring(1) : text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Turns the blocks the streamer is looking at into a diamond vein. Must be called from the main thread. */
    private void makeVein(Player player, int size) {
        if (!isActive(player)) return;

        Block target = player.getTargetBlock((Set<Material>) null, Math.max(1, config.getInt("VEIN_MAX_DISTANCE", 50)));
        if (target == null || !isReplaceable(target)) {
            player.sendMessage(ChatPointsTTV.msgPrefix + "There's no block in sight to turn into diamonds.");
            return;
        }

        List<Block> vein = new ArrayList<>();
        Set<Block> seen = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        queue.add(target);
        seen.add(target);

        BlockFace[] faces = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN};
        while (!queue.isEmpty() && vein.size() < size) {
            Block block = queue.poll();
            vein.add(block);

            List<BlockFace> order = new ArrayList<>(Arrays.asList(faces));
            Collections.shuffle(order);
            for (BlockFace face : order) {
                Block neighbour = block.getRelative(face);
                if (!seen.contains(neighbour) && isReplaceable(neighbour)) {
                    seen.add(neighbour);
                    queue.add(neighbour);
                }
            }
        }

        for (Block block : vein) block.setType(oreFor(block.getType()));
        player.sendMessage(ChatPointsTTV.msgPrefix + "A diamond vein of " + ChatColor.AQUA + vein.size() + ChatColor.WHITE + " blocks appeared where you're looking!");
    }

    private boolean isReplaceable(Block block) {
        if (block.isEmpty() || block.isLiquid()) return false;
        if (block.getState() instanceof InventoryHolder) return false;

        List<String> allowed = config.isList("VEIN_REPLACEABLE") ? config.getStringList("VEIN_REPLACEABLE") : DEFAULT_REPLACEABLE;
        for (String name : allowed) {
            if (name.equalsIgnoreCase(block.getType().name())) return true;
        }
        return false;
    }

    private boolean isDiamondOre(Material material) {
        return material.name().endsWith("DIAMOND_ORE");
    }

    /** Any ore (coal, iron, diamond...) and ancient debris. Ores are never part of the mining area. */
    private boolean isOre(Material material) {
        String name = material.name();
        return name.endsWith("_ORE") || name.equals("ANCIENT_DEBRIS");
    }

    private Material oreFor(Material original) {
        Material deepslate = Material.matchMaterial("DEEPSLATE_DIAMOND_ORE"); // Not in old versions
        if (deepslate != null && original.name().contains("DEEPSLATE")) return deepslate;
        return Material.DIAMOND_ORE;
    }

    // ------------------------------------------------------------------------------------------
    //  Mining
    // ------------------------------------------------------------------------------------------

    private String key(Block block) {
        return block.getWorld().getName() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
    }

    /**
     * While the module is on: a diamond ore adds progress; an ore is mined on its own (with its normal drops);
     * any other block is broken together with the blocks around it (a 3x3 area), without item drops.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e) {
        Player player = e.getPlayer();
        Session session = sessions.get(player.getUniqueId());
        if (session == null || areaGuard.contains(player.getUniqueId())) return; // Not doing the module, or an event we fired ourselves

        Block block = e.getBlock();
        Material type = block.getType();

        if (isDiamondOre(type) && !session.placed.remove(key(block))) adjust(player, 1); // Not placed by the streamer: it counts

        boolean ore = isOre(type);
        if (!config.getBoolean(ore ? "ORE_ITEM_DROPS" : "AREA_ITEM_DROPS", false)) { // Nothing drops by default
            e.setDropItems(false);
            e.setExpToDrop(0);
        }

        if (ore) return; // Ores are mined one by one
        if (config.getBoolean("AREA_BREAK", true)) breakArea(player, block);
    }

    /** The pickaxe can't be dropped while the module is on, and it doesn't stay in the drops of a death. */
    @EventHandler(ignoreCancelled = true)
    public void onDropItem(PlayerDropItemEvent e) {
        if (sessions.containsKey(e.getPlayer().getUniqueId()) && isPickaxe(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        e.getDrops().removeIf(this::isPickaxe);
    }

    /** If the server stopped while the module was on, the pickaxe is still in the inventory: take it away. */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (!sessions.containsKey(e.getPlayer().getUniqueId())) removePickaxes(e.getPlayer());
    }

    /** Breaks the blocks around the one the streamer mined, in the plane that faces them. Ores, containers and unbreakable blocks are left alone. */
    private void breakArea(Player player, Block center) {
        int radius = Math.max(0, Math.min(config.getInt("AREA_RADIUS", 1), 3));
        if (radius == 0) return;

        Vector direction = player.getLocation().getDirection();
        double x = Math.abs(direction.getX());
        double y = Math.abs(direction.getY());
        double z = Math.abs(direction.getZ());
        boolean drops = config.getBoolean("AREA_ITEM_DROPS", false);

        UUID id = player.getUniqueId();
        areaGuard.add(id);
        try {
            for (int a = -radius; a <= radius; a++) {
                for (int b = -radius; b <= radius; b++) {
                    if (a == 0 && b == 0) continue;

                    Block target;
                    if (y >= x && y >= z) target = center.getRelative(a, 0, b); // Looking up or down: the horizontal plane
                    else if (x >= z) target = center.getRelative(0, a, b); // Looking along X: the plane YZ
                    else target = center.getRelative(a, b, 0); // Looking along Z: the plane XY

                    if (!canBreakInArea(target)) continue;

                    BlockBreakEvent event = new BlockBreakEvent(target, player); // So protection plugins can say no
                    Bukkit.getPluginManager().callEvent(event);
                    if (event.isCancelled()) continue;

                    if (drops) target.breakNaturally(player.getInventory().getItemInMainHand());
                    else target.setType(Material.AIR, false); // No physics: nothing pops off and drops
                }
            }
        } finally {
            areaGuard.remove(id);
        }
    }

    private boolean canBreakInArea(Block block) {
        if (block.isEmpty() || block.isLiquid()) return false;

        Material type = block.getType();
        if (isOre(type) || isUnbreakable(type)) return false;
        if (type.name().equals("SPAWNER") || type.name().equals("MOB_SPAWNER")) return false;
        return !(block.getState() instanceof InventoryHolder);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e) {
        Session session = sessions.get(e.getPlayer().getUniqueId());
        if (session != null && isDiamondOre(e.getBlock().getType())) session.placed.add(key(e.getBlock()));
    }

    /** Instant mining while the module is on (except for blocks that can't be broken). */
    @EventHandler(ignoreCancelled = true)
    public void onBlockDamage(BlockDamageEvent e) {
        if (!sessions.containsKey(e.getPlayer().getUniqueId()) || !config.getBoolean("INSTA_MINING", true)) return;
        if (isUnbreakable(e.getBlock().getType())) return;

        e.setInstaBreak(true);
    }

    private boolean isUnbreakable(Material material) {
        String name = material.name();
        return name.equals("BEDROCK") || name.equals("BARRIER") || name.equals("LIGHT") || name.equals("JIGSAW") || name.equals("STRUCTURE_BLOCK")
            || name.equals("END_PORTAL") || name.equals("END_PORTAL_FRAME") || name.equals("END_GATEWAY") || name.equals("NETHER_PORTAL")
            || name.endsWith("COMMAND_BLOCK");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Session session = sessions.remove(e.getPlayer().getUniqueId());
        if (session != null) cleanup(e.getPlayer(), session);
        pendingGoals.remove(e.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------------------------------
    //  Menu
    // ------------------------------------------------------------------------------------------

    @Override
    public void openMenu(Player p, String subject) {
        Player target = Bukkit.getPlayerExact(subject);
        boolean active = target != null && isActive(target);
        int goal = target != null ? getGoal(target) : getDefaultGoal();
        Menus.ModeMenu menu = Menus.createModeMenu(36, "Diamond Search: " + subject, subject);

        List<String> status = new ArrayList<>();
        status.add(ChatColor.GRAY + "Status: " + (active ? ChatColor.GREEN + "running" : ChatColor.RED + "stopped"));
        if (active) {
            status.add(ChatColor.GRAY + "Progress: " + ChatColor.WHITE + getProgress(target) + "/" + goal);
            status.add(ChatColor.GRAY + "Wins: " + ChatColor.GOLD + getWins(target));
        }
        if (target == null) status.add(ChatColor.RED + "The streamer must be online.");
        status.add("");
        status.add(ChatColor.YELLOW + "Click to refresh");
        menu.set(4, Menus.item(Material.DIAMOND, ChatColor.AQUA + "Diamond Search", status.toArray(new String[0])), t -> openMenu(p, subject));

        int[] steps = {-10, -1, 1, 10};
        int[] slots = {10, 11, 15, 16};
        for (int i = 0; i < steps.length; i++) {
            int step = steps[i];
            menu.set(slots[i], Menus.item(step < 0 ? Material.RED_CONCRETE : Material.LIME_CONCRETE,
                (step < 0 ? ChatColor.RED : ChatColor.GREEN) + (step > 0 ? "+" : "") + step,
                ChatColor.GRAY + "Changes the goal."),
                t -> {
                    Player streamer = Bukkit.getPlayerExact(subject);
                    if (streamer == null) {
                        p.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + subject + " must be online.");
                        return;
                    }
                    setGoal(streamer, getGoal(streamer) + step);
                    openMenu(p, subject);
                });
        }

        menu.set(13, Menus.item(Material.DIAMOND_ORE, ChatColor.GOLD + "Goal: " + ChatColor.WHITE + goal + " diamonds",
            ChatColor.GRAY + "How many diamonds the streamer has to find.",
            "",
            ChatColor.YELLOW + "Click to type the goal in the chat"),
            t -> Menus.prompt(p, "Type the number of diamonds to find.", answer -> {
                Player streamer = Bukkit.getPlayerExact(subject);
                try {
                    int number = Integer.parseInt(answer);
                    if (streamer == null) p.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + subject + " must be online.");
                    else setGoal(streamer, number);
                } catch (NumberFormatException e) {
                    p.sendMessage(ChatColor.RED + "\"" + answer + "\" isn't a number.");
                }
                openMenu(p, subject);
            }, () -> openMenu(p, subject)));

        if (active) {
            menu.set(20, Menus.item(Material.SPONGE, ChatColor.YELLOW + "Reset progress",
                ChatColor.GRAY + "Sets the progress back to 0.",
                "",
                ChatColor.YELLOW + "Click to reset"),
                t -> {
                    reset(target);
                    openMenu(p, subject);
                });
        }

        if (target == null) {
            menu.set(22, Menus.item(Material.GRAY_DYE, ChatColor.GRAY + "Start", ChatColor.RED + "The streamer must be online."), null);
        } else if (active) {
            menu.set(22, Menus.item(Material.RED_CONCRETE, ChatColor.RED + "Stop",
                ChatColor.GRAY + "Ends the activity, gives everything back",
                ChatColor.GRAY + "and resets the wins.",
                "",
                ChatColor.YELLOW + "Click to stop"),
                t -> {
                    try {
                        stop(target);
                    } finally {
                        openMenu(p, subject);
                    }
                });
        } else {
            menu.set(22, Menus.item(Material.LIME_CONCRETE, ChatColor.GREEN + "Start",
                ChatColor.GRAY + "Adventure mode, night vision, an unbreakable",
                ChatColor.GRAY + "pickaxe and instant 3x3 mining, with no drops.",
                "",
                ChatColor.YELLOW + "Click to start"),
                t -> {
                    try {
                        start(target);
                    } finally {
                        openMenu(p, subject);
                    }
                });
        }

        menu.set(31, Menus.item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> Menus.openModes(p, subject));
        menu.open(p);
    }
}

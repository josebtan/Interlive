package me.gosdev.chatpointsttv.Modes;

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

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import net.md_5.bungee.api.ChatColor;

/**
 * Diamond Search: the streamer sets a goal of diamonds to find. A boss bar shows the progress, every diamond ore
 * the streamer mines adds to it and, while the mode is on, the streamer mines instantly.
 * The viewers can add or remove progress and turn the blocks the streamer is looking at into a diamond vein
 * (actions "progress" and "vein").
 */
public class DiamondSearchMode extends Mode implements Listener {
    private static class Session {
        private int goal;
        private int current;
        private boolean completed;
        private final BossBar bar;
        /** Diamond ores the streamer placed themselves: mining them doesn't count. */
        private final Set<String> placed = new HashSet<>();

        private Session(int goal, BossBar bar) {
            this.goal = goal;
            this.bar = bar;
        }
    }

    private static final List<String> DEFAULT_REPLACEABLE = Arrays.asList(
        "STONE", "GRANITE", "DIORITE", "ANDESITE", "DEEPSLATE", "TUFF", "CALCITE", "DIRT", "COARSE_DIRT", "PODZOL", "GRASS_BLOCK",
        "GRAVEL", "SAND", "RED_SAND", "SANDSTONE", "RED_SANDSTONE", "COBBLESTONE", "MOSSY_COBBLESTONE", "COBBLED_DEEPSLATE",
        "NETHERRACK", "BASALT", "BLACKSTONE", "END_STONE", "TERRACOTTA", "CLAY", "COAL_ORE", "IRON_ORE", "COPPER_ORE", "GOLD_ORE",
        "REDSTONE_ORE", "LAPIS_ORE", "EMERALD_ORE", "DEEPSLATE_COAL_ORE", "DEEPSLATE_IRON_ORE", "DEEPSLATE_COPPER_ORE",
        "DEEPSLATE_GOLD_ORE", "DEEPSLATE_REDSTONE_ORE", "DEEPSLATE_LAPIS_ORE", "DEEPSLATE_EMERALD_ORE");

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pendingGoals = new ConcurrentHashMap<>();
    private final FileConfiguration config;

    public DiamondSearchMode() {
        config = loadConfig();
    }

    @Override
    public String getId() {
        return "diamond-search";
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
            checkCompletion(player, session);
        } else {
            pendingGoals.put(player.getUniqueId(), clamped);
        }
    }

    public void start(Player player) {
        if (isActive(player)) return;

        Session session = new Session(getGoal(player), Bukkit.createBossBar("", parseColor("BOSSBAR_COLOR", BarColor.BLUE), parseStyle()));
        session.bar.addPlayer(player);
        sessions.put(player.getUniqueId(), session);
        updateBar(player, session);

        player.sendMessage(ChatPointsTTV.msgPrefix + "Diamond Search started! Goal: " + ChatColor.AQUA + session.goal + " diamonds" + ChatColor.WHITE + ".");
    }

    @Override
    public void stop(Player player) {
        Session session = sessions.remove(player.getUniqueId());
        if (session == null) return;

        session.bar.removeAll();
        if (player.isOnline()) player.sendMessage(ChatPointsTTV.msgPrefix + "Diamond Search stopped.");
    }

    @Override
    public void stopAll() {
        for (Session session : sessions.values()) session.bar.removeAll();
        sessions.clear();
    }

    public void reset(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) return;
        session.current = 0;
        checkCompletion(player, session);
    }

    /** Adds (or removes, if negative) progress. Must be called from the main thread. */
    private void adjust(Player player, int amount) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) return;

        session.current = Math.max(0, session.current + amount);
        checkCompletion(player, session);
    }

    private void checkCompletion(Player player, Session session) {
        boolean reached = session.current >= session.goal;
        if (reached && !session.completed) {
            session.completed = true;
            updateBar(player, session);
            complete(player, session);
        } else {
            if (!reached) session.completed = false;
            updateBar(player, session);
        }
    }

    private void complete(Player player, Session session) {
        player.sendTitle(color(replace(config.getString("COMPLETE_TITLE", "&aGoal reached!"), player, session)),
            color(replace(config.getString("COMPLETE_SUBTITLE", "&f{GOAL} diamonds found"), player, session)), 10, 70, 20);

        for (String command : config.getStringList("COMPLETE_COMMANDS")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), replace(command, player, session).replace("/", ""));
        }

        if (config.getBoolean("STOP_ON_COMPLETE", true)) {
            Bukkit.getScheduler().runTaskLater(ChatPointsTTV.getPlugin(), () -> {
                if (sessions.get(player.getUniqueId()) == session) stop(player);
            }, 20L * Math.max(0, config.getInt("STOP_DELAY", 10)));
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Boss bar
    // ------------------------------------------------------------------------------------------

    private void updateBar(Player player, Session session) {
        String key = session.completed ? "BOSSBAR_COMPLETE_TITLE" : "BOSSBAR_TITLE";
        String def = session.completed ? "&aDiamond Search - goal reached! &f{CURRENT}&7/&f{GOAL}" : "&bDiamond Search &7- &f{CURRENT}&7/&f{GOAL}";
        session.bar.setTitle(color(replace(config.getString(key, def), player, session)));
        session.bar.setColor(session.completed ? parseColor("BOSSBAR_COMPLETE_COLOR", BarColor.GREEN) : parseColor("BOSSBAR_COLOR", BarColor.BLUE));
        session.bar.setProgress(Math.max(0.0, Math.min(1.0, (double) session.current / Math.max(1, session.goal))));
    }

    private String replace(String text, Player player, Session session) {
        return text.replace("{CURRENT}", String.valueOf(session.current))
            .replace("{GOAL}", String.valueOf(session.goal))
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
    //  Actions from the events: MODE diamond-search progress +3 | MODE diamond-search vein [blocks]
    // ------------------------------------------------------------------------------------------

    @Override
    public String onAction(Player player, String action, String[] args) {
        switch (action.toLowerCase()) {
            case "progress": {
                if (args.length < 1) return "\"progress\" needs an amount, like +3 or -2.";
                Integer amount = parseInt(args[0]);
                if (amount == null) return "Invalid amount \"" + args[0] + "\".";
                Bukkit.getScheduler().runTask(ChatPointsTTV.getPlugin(), () -> adjust(player, amount));
                return null;
            }
            case "vein": {
                Integer size = args.length >= 1 ? parseInt(args[0]) : Integer.valueOf(config.getInt("VEIN_SIZE", 6));
                if (size == null || size < 1) return "Invalid vein size.";
                int finalSize = Math.min(size, 64);
                Bukkit.getScheduler().runTask(ChatPointsTTV.getPlugin(), () -> makeVein(player, finalSize));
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

    private Material oreFor(Material original) {
        Material deepslate = Material.matchMaterial("DEEPSLATE_DIAMOND_ORE"); // Not in old versions
        if (deepslate != null && original.name().contains("DEEPSLATE")) return deepslate;
        return Material.DIAMOND_ORE;
    }

    // ------------------------------------------------------------------------------------------
    //  Listeners
    // ------------------------------------------------------------------------------------------

    private String key(Block block) {
        return block.getWorld().getName() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e) {
        Session session = sessions.get(e.getPlayer().getUniqueId());
        if (session == null || !isDiamondOre(e.getBlock().getType())) return;
        if (session.placed.remove(key(e.getBlock()))) return; // The streamer placed it themselves

        adjust(e.getPlayer(), 1);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e) {
        Session session = sessions.get(e.getPlayer().getUniqueId());
        if (session != null && isDiamondOre(e.getBlock().getType())) session.placed.add(key(e.getBlock()));
    }

    /** Instant mining while the mode is on (except for blocks that can't be broken). */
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
        if (session != null) session.bar.removeAll();
        pendingGoals.remove(e.getPlayer().getUniqueId());
    }
}

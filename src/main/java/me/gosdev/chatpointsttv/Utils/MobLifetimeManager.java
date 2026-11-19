package me.gosdev.chatpointsttv.Utils;

import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.plugin.Plugin;

/**
 * Lifetime of the mobs created with SPAWN ... LIFETIME=seconds.
 *
 * Every mob with a lifetime is saved in plugins/Interlive/mob-lifetimes.yml with the moment it has to disappear (real
 * time, so the time keeps running while the server is off) and the chunk where it was last seen. Once per second the
 * expired mobs are removed:
 *  - if the mob is loaded, it is removed right away;
 *  - if it isn't (its chunk is unloaded, or the server was restarted), its chunk is loaded to remove it.
 * Also, when a chunk loads, any expired mob in it is removed.
 */
public class MobLifetimeManager implements Listener {
    private static final int MAX_CHUNK_LOADS_PER_SECOND = 5; // Don't lag the server if many mobs expire in unloaded chunks at once
    private static final int MAX_MISSES = 3; // Times a mob can fail to be found (it was killed some other way) before it is forgotten

    private static class Record {
        private final long expiresAt; // Milliseconds since the epoch
        private UUID world;
        private int chunkX;
        private int chunkZ;
        private int misses = 0;

        private Record(UUID world, int chunkX, int chunkZ, long expiresAt) {
            this.world = world;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.expiresAt = expiresAt;
        }
    }

    private static final Object LOCK = new Object(); // reload() disables the plugin from an async thread
    private static final Map<UUID, Record> records = new LinkedHashMap<>();
    private static Plugin plugin;
    private static File file;
    private static int taskId = -1;
    private static boolean dirty = false;
    private static MobLifetimeManager listener;

    /** Starts the manager (on enable and on reload): reads the saved mobs and starts checking them. Main thread. */
    public static void init(Plugin owner) {
        synchronized (LOCK) {
            shutdownLocked(false);

            plugin = owner;
            file = new File(owner.getDataFolder(), "mob-lifetimes.yml");
            load();

            listener = new MobLifetimeManager();
            Bukkit.getPluginManager().registerEvents(listener, owner);
            taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(owner, MobLifetimeManager::tick, 20L, 20L);
        }
    }

    /** Stops the manager and saves the mobs (on disable and on reload). It can be called from any thread. */
    public static void shutdown() {
        synchronized (LOCK) {
            shutdownLocked(true);
        }
    }

    private static void shutdownLocked(boolean refreshChunks) {
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = -1;
        }
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        if (plugin == null) return;

        if (refreshChunks && Bukkit.isPrimaryThread()) { // Remember where the loaded mobs are right now
            for (Map.Entry<UUID, Record> entry : records.entrySet()) {
                Entity e = Bukkit.getEntity(entry.getKey());
                if (e != null) updatePosition(entry.getValue(), e);
            }
        }
        save();
        records.clear();
        plugin = null;
    }

    /** Makes a mob disappear after the given seconds, even if the server restarts or its chunk is unloaded. Main thread. */
    public static void track(Entity entity, int seconds) {
        if (seconds <= 0) return;
        synchronized (LOCK) {
            if (plugin == null) return;
            Record record = new Record(entity.getWorld().getUID(), entity.getLocation().getBlockX() >> 4, entity.getLocation().getBlockZ() >> 4,
                System.currentTimeMillis() + seconds * 1000L);
            records.put(entity.getUniqueId(), record);
            dirty = true;
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Once per second
    // ------------------------------------------------------------------------------------------

    private static void tick() {
        synchronized (LOCK) {
            if (plugin == null) return;

            long now = System.currentTimeMillis();
            int chunkLoads = 0;

            for (Iterator<Map.Entry<UUID, Record>> it = records.entrySet().iterator(); it.hasNext();) {
                Map.Entry<UUID, Record> entry = it.next();
                Record record = entry.getValue();

                Entity e = Bukkit.getEntity(entry.getKey());
                if (e != null && e.isValid()) { // Loaded
                    if (now >= record.expiresAt) {
                        e.remove();
                        it.remove();
                        dirty = true;
                    } else {
                        updatePosition(record, e);
                    }
                    continue;
                }
                if (now < record.expiresAt) continue; // Not loaded, and it isn't time yet

                // Expired and not loaded: go to its chunk
                World world = Bukkit.getWorld(record.world);
                if (world == null) continue; // The world isn't loaded (yet): try again later

                if (!world.isChunkLoaded(record.chunkX, record.chunkZ)) {
                    if (chunkLoads >= MAX_CHUNK_LOADS_PER_SECOND) continue; // Next second
                    chunkLoads++;
                    if (!world.loadChunk(record.chunkX, record.chunkZ, false)) { // The chunk doesn't exist: the mob is gone
                        it.remove();
                        dirty = true;
                        continue;
                    }
                }

                Entity found = findInChunk(world.getChunkAt(record.chunkX, record.chunkZ), entry.getKey());
                if (found != null) {
                    found.remove();
                    it.remove();
                    dirty = true;
                } else if (++record.misses >= MAX_MISSES) { // Not there: it died or was removed in some other way
                    it.remove();
                    dirty = true;
                }
            }

            if (dirty) save();
        }
    }

    private static Entity findInChunk(Chunk chunk, UUID id) {
        for (Entity e : chunk.getEntities()) {
            if (e.getUniqueId().equals(id)) return e;
        }
        return null;
    }

    private static void updatePosition(Record record, Entity e) {
        UUID world = e.getWorld().getUID();
        int x = e.getLocation().getBlockX() >> 4;
        int z = e.getLocation().getBlockZ() >> 4;
        if (!world.equals(record.world) || x != record.chunkX || z != record.chunkZ) {
            record.world = world;
            record.chunkX = x;
            record.chunkZ = z;
            dirty = true;
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Chunks and deaths
    // ------------------------------------------------------------------------------------------

    /** Remember in which chunk each mob stays when its chunk is unloaded. */
    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent e) {
        synchronized (LOCK) {
            if (records.isEmpty()) return;
            for (Entity entity : e.getChunk().getEntities()) {
                Record record = records.get(entity.getUniqueId());
                if (record != null) updatePosition(record, entity);
            }
        }
    }

    /** Remove the expired mobs of a chunk that has just loaded (a tick later, so its entities are there). */
    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        synchronized (LOCK) {
            if (records.isEmpty() || plugin == null) return;
        }
        Chunk chunk = e.getChunk();
        Bukkit.getScheduler().runTask(plugin, () -> {
            synchronized (LOCK) {
                if (records.isEmpty() || !chunk.isLoaded()) return;
                long now = System.currentTimeMillis();
                for (Entity entity : chunk.getEntities()) {
                    Record record = records.get(entity.getUniqueId());
                    if (record == null) continue;
                    if (now >= record.expiresAt) {
                        entity.remove();
                        records.remove(entity.getUniqueId());
                        dirty = true;
                    } else {
                        updatePosition(record, entity);
                    }
                }
            }
        });
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        synchronized (LOCK) {
            if (records.remove(e.getEntity().getUniqueId()) != null) dirty = true;
        }
    }

    // ------------------------------------------------------------------------------------------
    //  File
    // ------------------------------------------------------------------------------------------

    private static void load() {
        records.clear();
        dirty = false;
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection mobs = yaml.getConfigurationSection("mobs");
        if (mobs == null) return;

        for (String key : mobs.getKeys(false)) {
            try {
                ConfigurationSection s = mobs.getConfigurationSection(key);
                if (s == null) continue;
                records.put(UUID.fromString(key), new Record(UUID.fromString(s.getString("world", "")), s.getInt("chunk-x"), s.getInt("chunk-z"), s.getLong("expires")));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Ignoring an invalid entry of mob-lifetimes.yml: " + key);
            }
        }
        if (!records.isEmpty()) plugin.getLogger().info("Tracking the lifetime of " + records.size() + " spawned mobs.");
    }

    private static void save() {
        if (file == null) return;
        dirty = false;

        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Record> entry : records.entrySet()) {
            String path = "mobs." + entry.getKey();
            Record r = entry.getValue();
            yaml.set(path + ".world", r.world.toString());
            yaml.set(path + ".chunk-x", r.chunkX);
            yaml.set(path + ".chunk-z", r.chunkZ);
            yaml.set(path + ".expires", r.expiresAt);
        }
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Couldn't save mob-lifetimes.yml: " + ex.getMessage());
            dirty = true;
        }
    }
}

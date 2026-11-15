package me.gosdev.chatpointsttv.Actions;

import java.lang.reflect.Method;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;

import me.gosdev.chatpointsttv.ChatPointsTTV;

public class SpawnAction extends BaseAction {
    /** Optional settings of a SPAWN action: LIFETIME=, TAME=, AGE= and COLLAR=. Null means "not set". */
    public static class Options {
        /** Seconds the mob lives before it is removed. Null or 0: it never disappears. */
        public Integer lifetimeSeconds = null;
        /** Tame the mob for the streamer. Null: tame it (only affects tameable mobs). */
        public Boolean tame = null;
        /** True: baby. False: adult. Null: leave the default. */
        public Boolean baby = null;
        /** Collar color (wolves and cats). Null: leave the default. */
        public DyeColor collar = null;
    }

    private EntityType entity;
    private Integer amount;
    private String name;
    private Player player;
    private boolean shouldGlow;
    private Options options;

    public SpawnAction(EntityType entity, String chatter, Optional<Integer> amount, Player target, Boolean shouldGlow) {
        this(entity, chatter, amount, target, shouldGlow, new Options());
    }

    public SpawnAction(EntityType entity, String chatter, Optional<Integer> amount, Player target, Boolean shouldGlow, Options options) {
        this.entity = entity;
        this.name = chatter;
        this.amount = amount.orElse(1);
        this.player = target;
        this.shouldGlow = shouldGlow;
        this.options = options == null ? new Options() : options;
    }

    @Override 
    public void run() {
        if (player == null || !player.isOnline()) {
            ChatPointsTTV.log.warning("Couldn't spawn " + entity + ": the target player is not online.");
            return;
        }

        for (int i = 0; i < amount; i++) {
            Bukkit.getScheduler().scheduleSyncDelayedTask(ChatPointsTTV.getPlugin(), () -> { // Entities should only be spawned synchronously
                if (!player.isOnline()) return;

                Entity e = player.getWorld().spawnEntity(player.getLocation(), entity);
                e.setGlowing(shouldGlow);
                if (name != null) {
                    e.setCustomName(name);
                    e.setCustomNameVisible(true);
                }

                applyAge(e);
                applyTaming(e);
                scheduleRemoval(e);
            });
        }
    }

    /** AGE=BABY / AGE=ADULT. */
    private void applyAge(Entity e) {
        if (options.baby == null) return;

        if (e instanceof Ageable) {
            Ageable a = (Ageable) e;
            if (options.baby) a.setBaby();
            else a.setAdult();
        } else if (e instanceof Zombie) { // Zombies (and variants) aren't Ageable
            ((Zombie) e).setBaby(options.baby);
        }
    }

    /**
     * Tameable mobs (wolves, cats, parrots, horses...) appear tamed by the streamer, so they follow them and obey
     * the usual commands (right click to sit down or stand up). TAME=false leaves them wild.
     */
    private void applyTaming(Entity e) {
        if (!(e instanceof Tameable)) return;
        if (options.tame != null && !options.tame) return;

        Tameable pet = (Tameable) e;
        pet.setTamed(true);
        pet.setOwner(player);

        if (options.collar != null) setCollarColor(e, options.collar);
    }

    private void setCollarColor(Entity e, DyeColor color) {
        if (e instanceof Wolf) {
            ((Wolf) e).setCollarColor(color);
            return;
        }
        try { // Other mobs with a collar (cats, Minecraft 1.14+) are reached by reflection: the plugin is built for 1.13
            Method m = e.getClass().getMethod("setCollarColor", DyeColor.class);
            m.invoke(e, color);
        } catch (ReflectiveOperationException ex) {
            // This mob has no collar: ignore it
        }
    }

    /** LIFETIME=<seconds>: removes the mob when its time is up (if it is still there). */
    private void scheduleRemoval(Entity e) {
        if (options.lifetimeSeconds == null || options.lifetimeSeconds <= 0) return;

        Bukkit.getScheduler().runTaskLater(ChatPointsTTV.getPlugin(), () -> {
            if (e.isValid()) e.remove();
        }, options.lifetimeSeconds * 20L);
    }
}

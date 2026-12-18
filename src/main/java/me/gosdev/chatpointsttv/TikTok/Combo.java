package me.gosdev.chatpointsttv.TikTok;

import io.github.jwdeveloper.tiktok.data.events.social.TikTokLikeEvent;
import me.gosdev.chatpointsttv.ChatPointsTTV;
import org.bukkit.Bukkit;

import java.util.concurrent.TimeUnit;

public class Combo {
    private final int TIMEOUT = 5;
    private volatile int timer = 0;
    private boolean closed = false;

    private final String key;
    private final String userName;
    private final String hostName;
    private int count;

    public Combo(TikTokLikeEvent eventInfo, String key, String hostName, int count) {
        this.key = key;
        this.userName = eventInfo.getUser().getName().toString();
        this.hostName = hostName;
        this.count = count;

        countdown();
    }

    /** Adds likes to the combo. Returns false if the combo has already finished (the caller must start a new one). */
    public synchronized boolean add(int count) {
        if (closed) return false;
        timer = TIMEOUT;
        this.count += count;
        return true;
    }

    private synchronized int close() {
        closed = true;
        return count;
    }

    public int getCount() {
        return count;
    }

    public String getUserName() {
        return userName;
    }

    public String getHostName() {
        return hostName;
    }

    public String getKey() {
        return key;
    }

    public void onComboFinish() {
        close();
        ChatPointsTTV.getTikTok().getEventHandler().activeCombos.remove(key, this);
        ChatPointsTTV.getTikTok().getEventHandler().onLikeComboFinish(this);
    }

    private void countdown() {
        Bukkit.getScheduler().runTaskAsynchronously(ChatPointsTTV.getPlugin(), () -> {
            try {
                for (timer = TIMEOUT; timer >= 0; timer--) {
                    TimeUnit.SECONDS.sleep(1);
                }

                onComboFinish();
            } catch (InterruptedException ignored) {}
        });
    }
}

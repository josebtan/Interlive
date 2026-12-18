package me.gosdev.chatpointsttv.TikTok;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.Optional;

import io.github.jwdeveloper.tiktok.data.events.gift.TikTokGiftComboEvent;
import io.github.jwdeveloper.tiktok.data.events.social.TikTokFollowEvent;
import io.github.jwdeveloper.tiktok.data.events.social.TikTokLikeEvent;
import io.github.jwdeveloper.tiktok.data.events.social.TikTokShareEvent;
import java.util.ArrayList;
import java.util.List;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import me.gosdev.chatpointsttv.Events.CPTTV_EventHandler;
import me.gosdev.chatpointsttv.Events.Event;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.Utils.FollowerLog;

public class TikTokEvents {
    public final ConcurrentHashMap<String, Combo> activeCombos = new ConcurrentHashMap<>();
    /** Likes that did not reach the threshold yet (or were left over), per host and viewer. */
    private final ConcurrentHashMap<String, Integer> leftoverLikes = new ConcurrentHashMap<>();
    private static final int MAX_TIMES_PER_COMBO = 20;

    public void onLike(TikTokLikeEvent event, String hostName) {
        String key = hostName + "|" + event.getUser().getId();
        int likes = event.getLikes();
        activeCombos.compute(key, (k, combo) -> {
            if (combo != null && combo.add(likes)) return combo;
            return new Combo(event, key, hostName, likes);
        });
    }

    public void onLikeComboFinish(Combo combo) {
        // Likes accumulate: leftovers from earlier combos count toward the next threshold
        int total = combo.getCount() + leftoverLikes.getOrDefault(combo.getKey(), 0);

        for (Event reward : eventsFor(combo.getHostName(), TikTokEventType.LIKE)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(combo.getHostName())) continue;
            try {
                int threshold = Integer.parseInt(reward.getEvent());
                if (threshold <= 0 || total < threshold) continue;

                int times = Math.min(total / threshold, MAX_TIMES_PER_COMBO);
                leftoverLikes.put(combo.getKey(), total - times * threshold);
                CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.LIKE, reward, combo.getUserName(), combo.getHostName(), Optional.empty(), Optional.of(total), times);
                return;
            } catch (NumberFormatException e) {
                ChatPointsTTV.log.warning("Invalid like combo amount: " + reward.getEvent());
                return;
            }
        }
        leftoverLikes.put(combo.getKey(), total); // threshold not reached yet: keep them
    }

    public void onGift(TikTokGiftComboEvent event, String hostName) {
        for (Event reward : eventsFor(hostName, TikTokEventType.GIFT)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(hostName)) continue;

            if (event.getGift().getName().equalsIgnoreCase(reward.getEvent()) || reward.getEvent().equalsIgnoreCase("any")) {
                CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.GIFT, reward, event.getUser().getProfileName(), hostName, Optional.of(event.getGift().getName()), Optional.of(event.getCombo()));
                return;
            }
        }
    }

    public void onFollow(TikTokFollowEvent event, String hostName) {
        if (FollowerLog.isEnabled && event.getUser().getId() != -1) { // uID = -1 -> Test Event
            String hostId = ChatPointsTTV.getTikTok().getClients().get(hostName).getRoomInfo().getHost().getId().toString();

            if (FollowerLog.wasFollowing(Platforms.TIKTOK, hostId, event.getUser().getId().toString())) return;
            FollowerLog.addFollower(Platforms.TIKTOK, hostId, event.getUser().getId().toString());
        }

        for (Event reward : eventsFor(hostName, TikTokEventType.FOLLOW)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(hostName)) continue;

            CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.FOLLOW, reward, event.getUser().getProfileName(), hostName, Optional.empty(), Optional.empty());
            return;
        }
    }

    public void onShare(TikTokShareEvent event, String hostName) {
        for (Event reward : eventsFor(hostName, TikTokEventType.SHARE)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(hostName)) continue;

            CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.SHARE, reward, event.getUser().getProfileName(), hostName, Optional.empty(), Optional.empty());
            return;
        }
    }

    /** Events configured in the profile that the streamer of this channel is using. */
    private static List<Event> eventsFor(String hostName, TikTokEventType type) {
        List<Event> events = CPTTV_EventHandler.getActions(ProfileManager.getConfigFor(Platforms.TIKTOK, hostName), type);
        return events != null ? events : new ArrayList<>();
    }
}

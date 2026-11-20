package me.gosdev.chatpointsttv.TikTok;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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
    public Map<String, Combo> activeCombos = new ConcurrentHashMap<>();

    public void onLike(TikTokLikeEvent event, String hostName) {
        // One combo per viewer AND per live: a viewer in two lives (or two test users) must not share a combo
        String key = Combo.keyOf(hostName, event.getUser().getId().toString(), event.getUser().getName().toString());
        Combo combo = activeCombos.get(key);
        if (combo != null) {
            combo.add(event.getLikes());
        } else {
            activeCombos.put(key, new Combo(event, hostName, event.getLikes(), true));
        }
    }

    /** Test likes: the combo is closed right away (no 5 seconds of waiting). Returns whether an event matched. */
    public boolean onTestLike(TikTokLikeEvent event, String hostName) {
        return onLikeComboFinish(new Combo(event, hostName, event.getLikes(), false));
    }

    /** Returns whether an event of the configuration matched. */
    public boolean onLikeComboFinish(Combo combo) {
        for (Event reward : eventsFor(combo.getHostName(), TikTokEventType.LIKE)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(combo.getHostName())) continue;
            try {
                if (combo.getCount() >= Integer.parseInt(reward.getEvent())) {
                    CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.LIKE, reward, combo.getUserName(), combo.getHostName(), Optional.empty(), Optional.of(combo.getCount()));
                    return true;
                }

            } catch (NumberFormatException e) {
                ChatPointsTTV.log.warning("Invalid like combo amount: " + reward.getEvent());
                return false;
            }
        }
        return false;
    }

    public boolean onGift(TikTokGiftComboEvent event, String hostName) {
        for (Event reward : eventsFor(hostName, TikTokEventType.GIFT)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(hostName)) continue;

            if (event.getGift().getName().equalsIgnoreCase(reward.getEvent()) || reward.getEvent().equalsIgnoreCase("any")) {
                CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.GIFT, reward, event.getUser().getProfileName(), hostName, Optional.of(event.getGift().getName()), Optional.of(event.getCombo()));
                return true;
            }
        }
        return false;
    }

    public boolean onFollow(TikTokFollowEvent event, String hostName) {
        if (FollowerLog.isEnabled && event.getUser().getId() != -1) { // uID = -1 -> Test Event
            String hostId = ChatPointsTTV.getTikTok().getClients().get(hostName).getRoomInfo().getHost().getId().toString();

            if (FollowerLog.wasFollowing(Platforms.TIKTOK, hostId, event.getUser().getId().toString())) return false;
            FollowerLog.addFollower(Platforms.TIKTOK, hostId, event.getUser().getId().toString());
        }

        for (Event reward : eventsFor(hostName, TikTokEventType.FOLLOW)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(hostName)) continue;

            CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.FOLLOW, reward, event.getUser().getProfileName(), hostName, Optional.empty(), Optional.empty());
            return true;
        }
        return false;
    }

    public boolean onShare(TikTokShareEvent event, String hostName) {
        for (Event reward : eventsFor(hostName, TikTokEventType.SHARE)) {
            if (!reward.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !reward.getTargetChannel().equals(hostName)) continue;

            CPTTV_EventHandler.onEvent(Platforms.TIKTOK, TikTokEventType.SHARE, reward, event.getUser().getProfileName(), hostName, Optional.empty(), Optional.empty());
            return true;
        }
        return false;
    }

    /** Events configured in the profile that the streamer of this channel is using. */
    private static List<Event> eventsFor(String hostName, TikTokEventType type) {
        List<Event> events = CPTTV_EventHandler.getActions(ProfileManager.getConfigFor(Platforms.TIKTOK, hostName), type);
        return events != null ? events : new ArrayList<>();
    }
}

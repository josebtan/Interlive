package me.gosdev.chatpointsttv.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

import com.github.twitch4j.common.enums.SubscriptionPlan;
import com.github.twitch4j.eventsub.events.ChannelChatMessageEvent;
import com.github.twitch4j.eventsub.events.ChannelChatNotificationEvent;
import com.github.twitch4j.eventsub.events.ChannelFollowEvent;
import com.github.twitch4j.eventsub.events.ChannelRaidEvent;
import com.github.twitch4j.eventsub.events.CustomRewardRedemptionAddEvent;
import com.github.twitch4j.eventsub.events.EventSubEvent;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Events.CPTTV_EventHandler;
import me.gosdev.chatpointsttv.Events.Event;
import me.gosdev.chatpointsttv.Events.EventType;
import me.gosdev.chatpointsttv.GUI.Menus;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.TikTok.TikTokClient;
import me.gosdev.chatpointsttv.TikTok.TikTokEventTest;
import me.gosdev.chatpointsttv.TikTok.TikTokEventType;
import me.gosdev.chatpointsttv.TikTok.TikTokEvents;
import me.gosdev.chatpointsttv.Twitch.TwitchClient;
import me.gosdev.chatpointsttv.Twitch.TwitchEventTest;
import me.gosdev.chatpointsttv.Twitch.TwitchEventType;

import io.github.jwdeveloper.tiktok.data.models.gifts.Gift;

/**
 * Test events (/il tiktok test, /il twitch test, /il test and the test menu).
 * Everything goes through here so every way of testing behaves the same and, above all, tells the sender
 * WHY an event didn't run instead of silently doing nothing.
 */
public class TestEvents {
    private static final long TEST_WINDOW_MS = 10000;
    private static final Map<String, Long> activeTests = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------------------------------
    //  Test marker: lets test events skip checks that only make sense for real ones (the channel being live)
    // ------------------------------------------------------------------------------------------

    private static String testKey(Platforms platform, String channel) {
        return platform + ":" + (channel == null ? "" : channel.toLowerCase());
    }

    private static void markTest(Platforms platform, String channel) {
        activeTests.put(testKey(platform, channel), System.currentTimeMillis() + TEST_WINDOW_MS);
    }

    /** Whether a test event of this channel has just been sent (so it must run even if the channel is offline). */
    public static boolean isTest(Platforms platform, String channel) {
        Long until = activeTests.get(testKey(platform, channel));
        if (until == null) return false;
        if (System.currentTimeMillis() > until) {
            activeTests.remove(testKey(platform, channel));
            return false;
        }
        return true;
    }


    /** Sends a message to the sender. If a menu covers the chat, the first line is also shown in the action bar. */
    private static void reply(CommandSender sender, String message) {
        sender.sendMessage(message);
        if (sender instanceof Player && Menus.hasMenuOpen((Player) sender)) {
            String firstLine = message.split("\n")[0];
            ((Player) sender).spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(firstLine));
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Checks
    // ------------------------------------------------------------------------------------------

    /** Why the events of this channel wouldn't run right now, or null if they would. */
    public static String blockedReason(Platforms platform, String channel) {
        if (!ProfileManager.eventsEnabled) {
            return "Events are switched off for the whole server (admin menu > Events).";
        }

        Player streamer = StreamerUtils.getPlayer(platform, channel);
        if (streamer == null) {
            return "The player linked to " + platform.getName() + " channel \"" + channel + "\" (" + StreamerUtils.getMinecraftName(platform, channel)
                + ") isn't online. Link the account with /il " + platform.toString().toLowerCase() + " link.";
        }
        if (!ProfileManager.areEventsEnabledFor(streamer.getName())) {
            return "The events of " + streamer.getName() + " are switched off (menu > Events).";
        }
        if (!StreamerUtils.isWorldEnabled(streamer.getName(), streamer.getWorld())) {
            return streamer.getName() + " is in the world \"" + streamer.getWorld().getName() + "\", where events don't work (menu > Events > Worlds, or ENABLED_WORLDS in config.yml).";
        }
        return null;
    }

    /** What is configured for a type of event in the profile of a channel (shown when a test matches nothing). */
    public static String configuredHint(Platforms platform, String channel, EventType type) {
        String profile = ProfileManager.getProfileFor(platform, channel);
        List<Event> events = CPTTV_EventHandler.getActions(ProfileManager.getConfigFor(platform, channel), type);
        if (events == null || events.isEmpty()) {
            return "The profile \"" + profile + "\" has no " + type.toString().toLowerCase().replace('_', ' ') + " events.";
        }

        List<String> keys = new ArrayList<>();
        boolean any = false;
        for (Event event : events) {
            if (!event.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !event.getTargetChannel().equalsIgnoreCase(channel)) continue;
            any = true;
            if (event.getEvent() != null) keys.add(event.getEvent());
        }
        if (!any) return "The profile \"" + profile + "\" has " + type.toString().toLowerCase().replace('_', ' ') + " events, but none for the channel " + channel + ".";
        if (keys.isEmpty()) return "";
        return "Configured in \"" + profile + "\": " + String.join(", ", keys);
    }

    private static Integer positive(CommandSender sender, String text, String what) {
        try {
            int value = Integer.parseInt(text);
            if (value > 0) return value;
        } catch (NumberFormatException ignored) {}
        reply(sender, ChatColor.RED + "Invalid " + what + ": " + text + " (it must be a number greater than 0).");
        return null;
    }

    private static void sent(CommandSender sender, Platforms platform, String type, String channel) {
        Player streamer = StreamerUtils.getPlayer(platform, channel);
        reply(sender, ChatColor.GREEN + "Test event sent! " + ChatColor.GRAY + "(" + platform.getName() + " " + type + " of " + channel
            + (streamer != null ? " -> " + streamer.getName() : "") + ")");
    }

    // ------------------------------------------------------------------------------------------
    //  TikTok
    // ------------------------------------------------------------------------------------------

    /**
     * Mocks a TikTok event. The event goes straight to the handlers of the plugin (it doesn't depend on the channel being live
     * or on TikTok's list of gifts) and the sender is told whether an event of the configuration matched.
     * extra: likes -> [amount]; gift -> [gift name, amount].
     */
    public static void tiktok(CommandSender sender, String type, String viewer, String channel, String... extra) {
        TikTokClient tiktok = ChatPointsTTV.getTikTok();
        if (tiktok == null || !tiktok.isStarted()) {
            reply(sender, ChatColor.RED + "You must start the TikTok Module first! (/il tiktok start)");
            return;
        }

        String host = channel.toLowerCase();
        String reason = blockedReason(Platforms.TIKTOK, host);
        if (reason != null) {
            reply(sender, ChatColor.RED + "The test wasn't sent: " + reason);
            return;
        }

        TikTokEvents handler = tiktok.getEventHandler();
        boolean matched;
        EventType eventType;

        switch (type.toLowerCase()) {
            case "follow":
                eventType = TikTokEventType.FOLLOW;
                matched = handler.onFollow(TikTokEventTest.FollowEvent(viewer), host);
                break;

            case "share":
                eventType = TikTokEventType.SHARE;
                matched = handler.onShare(TikTokEventTest.ShareEvent(viewer), host);
                break;

            case "like":
                eventType = TikTokEventType.LIKE;
                if (extra.length < 1) {
                    reply(sender, ChatColor.RED + "Usage: /il tiktok test like <viewer> <channel> <likes>");
                    return;
                }
                Integer likes = positive(sender, extra[0], "like amount");
                if (likes == null) return;
                matched = handler.onTestLike(TikTokEventTest.LikeEvent(viewer, likes), host); // Instant: it doesn't wait for the combo to end
                break;

            case "gift":
                eventType = TikTokEventType.GIFT;
                if (extra.length < 2) {
                    reply(sender, ChatColor.RED + "Usage: /il tiktok test gift <viewer> <channel> <gift> <amount> (gifts with spaces go in quotes)");
                    return;
                }
                Integer amount = positive(sender, extra[1], "gift amount");
                if (amount == null) return;
                matched = handler.onGift(TikTokEventTest.GiftEvent(viewer, TikTokEventTest.generateUser(host), new Gift(0, extra[0], 0, ""), amount), host);
                break;

            default:
                reply(sender, ChatColor.RED + "Unknown test type: " + type + ". Use follow, like, gift or share.");
                return;
        }

        if (matched) {
            sent(sender, Platforms.TIKTOK, type.toLowerCase(), channel);
        } else {
            String hint = configuredHint(Platforms.TIKTOK, host, eventType);
            String extraInfo = "";
            if (eventType == TikTokEventType.LIKE) extraInfo = " The likes must reach the minimum of one of the events.";
            if (eventType == TikTokEventType.GIFT) extraInfo = " The gift name must be exactly one of the configured ones (capital letters don't matter).";
            reply(sender, ChatColor.YELLOW + "No " + type.toLowerCase() + " event matched, so nothing ran." + extraInfo + (hint.isEmpty() ? "" : "\n" + ChatColor.GRAY + hint));
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Twitch
    // ------------------------------------------------------------------------------------------

    /**
     * Mocks a Twitch event through the same event manager the real ones use.
     * extra: channelpoints -> [reward, user input...]; cheer, subgift, raid -> [amount]; sub -> [plan].
     */
    public static void twitch(CommandSender sender, String type, String viewer, String channel, String... extra) {
        TwitchClient twitch = ChatPointsTTV.getTwitch();
        if (twitch == null || !twitch.isStarted()) {
            reply(sender, ChatColor.RED + "You must start the Twitch Module first! (/il twitch start)");
            return;
        }
        if (!twitch.isAccountConnected()) {
            reply(sender, ChatColor.RED + "You must link a Twitch account in order to run test events!");
            return;
        }

        String reason = blockedReason(Platforms.TWITCH, channel);
        if (reason != null) {
            reply(sender, ChatColor.RED + "The test wasn't sent: " + reason);
            return;
        }

        EventType eventType;
        EventSubEvent event;

        try {
            switch (type.toLowerCase()) {
                case "channelpoints":
                    eventType = TwitchEventType.CHANNEL_POINTS;
                    if (extra.length < 1) {
                        reply(sender, ChatColor.RED + "Usage: /il twitch test channelpoints <redeemer> <channel> <reward> [userInput]");
                        return;
                    }
                    String userInput = extra.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(extra, 1, extra.length)) : null;
                    CustomRewardRedemptionAddEvent points = TwitchEventTest.ChannelPointsRedemptionEvent(channel, viewer, extra[0], Optional.ofNullable(userInput));
                    event = points;
                    break;

                case "follow":
                    eventType = TwitchEventType.FOLLOW;
                    ChannelFollowEvent follow = TwitchEventTest.FollowEvent(channel, viewer);
                    event = follow;
                    break;

                case "cheer":
                    eventType = TwitchEventType.CHEER;
                    if (extra.length < 1) {
                        reply(sender, ChatColor.RED + "Usage: /il twitch test cheer <user> <channel> <bits>");
                        return;
                    }
                    Integer bits = positive(sender, extra[0], "cheer amount");
                    if (bits == null) return;
                    ChannelChatMessageEvent cheer = TwitchEventTest.CheerEvent(channel, viewer, bits);
                    event = cheer;
                    break;

                case "sub":
                    eventType = TwitchEventType.SUB;
                    if (extra.length < 1) {
                        reply(sender, ChatColor.RED + "Usage: /il twitch test sub <user> <channel> <TWITCH_PRIME|TIER1|TIER2|TIER3>");
                        return;
                    }
                    SubscriptionPlan plan;
                    try {
                        plan = SubscriptionPlan.valueOf(extra[0].toUpperCase());
                    } catch (IllegalArgumentException e) {
                        reply(sender, ChatColor.RED + "Invalid subscription tier: " + extra[0] + ". Use TWITCH_PRIME, TIER1, TIER2 or TIER3.");
                        return;
                    }
                    ChannelChatNotificationEvent sub = TwitchEventTest.SubEvent(channel, viewer, plan);
                    event = sub;
                    break;

                case "subgift":
                    eventType = TwitchEventType.GIFT;
                    if (extra.length < 1) {
                        reply(sender, ChatColor.RED + "Usage: /il twitch test subgift <user> <channel> <amount>");
                        return;
                    }
                    Integer gifted = positive(sender, extra[0], "gifted subs amount");
                    if (gifted == null) return;
                    ChannelChatNotificationEvent gift = TwitchEventTest.SubGiftEvent(channel, viewer, gifted);
                    event = gift;
                    break;

                case "raid":
                    eventType = TwitchEventType.RAID;
                    if (extra.length < 1) {
                        reply(sender, ChatColor.RED + "Usage: /il twitch test raid <raider> <channel> <viewers>");
                        return;
                    }
                    Integer viewers = positive(sender, extra[0], "viewer amount");
                    if (viewers == null) return;
                    ChannelRaidEvent raid = TwitchEventTest.RaidReward(channel, viewer, viewers);
                    event = raid;
                    break;

                default:
                    reply(sender, ChatColor.RED + "Unknown test type: " + type + ". Use channelpoints, follow, cheer, sub, subgift or raid.");
                    return;
            }

            if (CPTTV_EventHandler.getActions(ProfileManager.getConfigFor(Platforms.TWITCH, channel), eventType) == null) {
                reply(sender, ChatColor.YELLOW + "Nothing to run. " + configuredHint(Platforms.TWITCH, channel, eventType));
                return;
            }

            markTest(Platforms.TWITCH, channel); // It must run even if the channel isn't live
            twitch.getClient().getEventManager().publish(event);
        } catch (RuntimeException e) {
            reply(sender, ChatColor.RED + "Couldn't send the test event: " + e.getMessage());
            return;
        }

        sent(sender, Platforms.TWITCH, type.toLowerCase(), channel);
        String hint = configuredHint(Platforms.TWITCH, channel, eventType);
        if (!hint.isEmpty()) reply(sender, ChatColor.GRAY + hint + " If none of them matches, nothing will run.");
    }
}

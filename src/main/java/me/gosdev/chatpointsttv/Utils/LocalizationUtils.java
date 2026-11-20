package me.gosdev.chatpointsttv.Utils;

import java.util.ArrayList;

import me.gosdev.chatpointsttv.Platforms;
import net.md_5.bungee.api.ChatColor;

public class LocalizationUtils {
    public static String replacePlaceholders(String in, String username, String channel, String event, Integer amount, Platforms platform) {
        String out = in;

        if (username != null) {
            out = out.replace("{USERNAME}", username + ChatColor.RESET);
        }
        if (channel != null) {
            out = out.replace("{CHANNEL}", channel);
        }
        if (event != null) {
            out = out.replace("{EVENT}", event + ChatColor.RESET);
        }
        if (amount != null) {
            out = out.replace("{AMOUNT}", amount.toString() + ChatColor.RESET);
        }

        return out;
    }

    private static boolean endsWithUnescapedQuote(String s) {
        return s.endsWith("\"") && !s.endsWith("\\\"");
    }

    /**
     * Joins the arguments between quotes into one ("Heart Me" -> Heart Me). It works for one word too ("Rose"):
     * the closing quote can be in the same argument where the quote opens. A quote that is never closed is left as it is.
     */
    public static String[] parseQuotes(String[] in) {
        ArrayList<String> args = new ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            String arg = in[i];
            if (!arg.startsWith("\"")) {
                args.add(arg.replace("\\\"", "\""));
                continue;
            }

            StringBuilder sb = new StringBuilder(arg.substring(1));
            int last = i;
            boolean closed = arg.length() > 1 && endsWithUnescapedQuote(arg); // "word"
            while (!closed && last + 1 < in.length) {
                last++;
                sb.append(" ").append(in[last]);
                closed = endsWithUnescapedQuote(in[last]);
            }

            if (closed) {
                sb.setLength(sb.length() - 1); // Closing quote
                args.add(sb.toString().replace("\\\"", "\""));
                i = last;
            } else {
                args.add(arg.replace("\\\"", "\"")); // Never closed: leave it alone
            }
        }
        return args.toArray(new String[0]);
    }
}

package me.gosdev.chatpointsttv.Utils;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces {random:a|b|c} tags in a command with one of the options, picked at random each time the command runs.
 */
public class RandomTag {
    private static final Pattern TAG = Pattern.compile("\\{random:([^{}]*)\\}", Pattern.CASE_INSENSITIVE);

    public static String replace(String text) {
        Matcher m = TAG.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String[] options = m.group(1).split("\\|", -1);
            String pick = options[ThreadLocalRandom.current().nextInt(options.length)].trim();
            m.appendReplacement(sb, Matcher.quoteReplacement(pick));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}

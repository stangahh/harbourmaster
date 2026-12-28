package com.harbourmaster.data;

import com.harbourmaster.model.Port;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.MenuEntry;
import net.runelite.client.util.Text;

public final class CharterMenuSwapper {
    private static final Pattern CHARTER_PREFIX = Pattern.compile("^Charter[- ]to ", Pattern.CASE_INSENSITIVE);
    private static final Pattern APOSTROPHES = Pattern.compile("[’'`]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private CharterMenuSwapper() {}

    public static boolean promoteCharter(MenuEntry[] entries, Port destination) {
        int selected = -1;
        for (int index = entries.length - 1; index >= 0; index--) {
            MenuEntry entry = entries[index];
            if (entry.isDeprioritized() || !isTraderCrewmember(entry.getTarget())) {
                continue;
            }
            String option = Text.removeTags(entry.getOption()).trim();
            if (matchesCharterDestination(option, destination)) {
                selected = index;
                break;
            }
            if (selected == -1 && option.equalsIgnoreCase("Charter")) {
                selected = index;
            }
        }
        if (selected == -1 || selected == entries.length - 1) {
            return false;
        }
        MenuEntry charter = entries[selected];
        System.arraycopy(entries, selected + 1, entries, selected, entries.length - selected - 1);
        entries[entries.length - 1] = charter;
        return true;
    }

    public static boolean isTraderCrewmember(String target) {
        if (target == null) {
            return false;
        }
        String name = Text.removeTags(target).trim().toLowerCase(Locale.ROOT);
        return name.equals("trader crewmember") || name.startsWith("trader crewmember ");
    }

    static boolean matchesCharterDestination(String option, Port destination) {
        Matcher prefix = CHARTER_PREFIX.matcher(option);
        return prefix.find()
                && normalizePortName(option.substring(prefix.end())).equals(normalizePortName(destination.name));
    }

    public static boolean matchesCharterWidgetText(String text, Port destination) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        String label = Text.removeTags(text).trim();
        if (label.length() > 2 && label.charAt(1) == ':') {
            label = label.substring(2).trim();
        }
        return normalizePortName(CHARTER_PREFIX.matcher(label).replaceFirst(""))
                .equals(normalizePortName(destination.name));
    }

    private static String normalizePortName(String name) {
        String normalized =
                APOSTROPHES.matcher(name.trim().toLowerCase(Locale.ROOT)).replaceAll("");
        return WHITESPACE
                .matcher(normalized.startsWith("the ") ? normalized.substring(4) : normalized)
                .replaceAll(" ");
    }
}

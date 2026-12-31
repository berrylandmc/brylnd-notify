package dev.sono.brylndnotify.config;

import dev.sono.brylndnotify.condition.Condition;
import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * One text of a boss bar or action bar, with an optional set of conditions.
 */
public final class TextEntry {

    private final int duration;
    private final String text;
    private final String background;
    private final List<Condition> conditions;

    public TextEntry(int duration, String text, List<Condition> conditions) {
        this(duration, text, null, conditions);
    }

    public TextEntry(int duration, String text, String background, List<Condition> conditions) {
        this.duration = duration;
        this.text = text;
        this.background = background;
        this.conditions = List.copyOf(conditions);
    }

    /**
     * Duration in ticks. A value of -1 means the text stays on screen.
     */
    public int duration() {
        return duration;
    }

    public boolean isSticky() {
        return duration == -1;
    }

    public String text() {
        return text;
    }

    public String background() {
        return background;
    }

    public boolean conditionsMet(Player player, long currentTick, TextRenderer renderer) {
        for (Condition condition : conditions) {
            if (!condition.test(player, currentTick, renderer)) {
                return false;
            }
        }
        return true;
    }

    public void clearCache(UUID playerId) {
        for (Condition condition : conditions) {
            condition.clearCache(playerId);
        }
    }
}

package dev.sono.brylndnotify.config;

import dev.sono.brylndnotify.condition.Condition;
import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * A parsed action bar entry from configs/actionbars.yml.
 */
public final class ActionBarDefinition {

    private final String id;
    private final List<Condition> conditions;
    private final List<TextEntry> texts;

    public ActionBarDefinition(String id, List<Condition> conditions, List<TextEntry> texts) {
        this.id = id;
        this.conditions = List.copyOf(conditions);
        this.texts = List.copyOf(texts);
    }

    public String id() {
        return id;
    }

    public List<TextEntry> texts() {
        return texts;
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
        for (TextEntry text : texts) {
            text.clearCache(playerId);
        }
    }
}

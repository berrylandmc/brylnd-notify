package dev.sono.brylndnotify.config;

import net.kyori.adventure.bossbar.BossBar;
import dev.sono.brylndnotify.condition.Condition;
import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * A parsed boss bar entry from configs/bossbars.yml.
 */
public final class BossBarDefinition {

    private final String id;
    private final BossBar.Color color;
    private final BossBar.Overlay overlay;
    private final float progress;
    private final List<Condition> conditions;
    private final List<TextEntry> texts;

    public BossBarDefinition(
            String id,
            BossBar.Color color,
            BossBar.Overlay overlay,
            float progress,
            List<Condition> conditions,
            List<TextEntry> texts
    ) {
        this.id = id;
        this.color = color;
        this.overlay = overlay;
        this.progress = progress;
        this.conditions = List.copyOf(conditions);
        this.texts = List.copyOf(texts);
    }

    public String id() {
        return id;
    }

    public BossBar.Color color() {
        return color;
    }

    public BossBar.Overlay overlay() {
        return overlay;
    }

    public float progress() {
        return progress;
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

package dev.sono.brylndnotify.config;

import java.util.List;
import java.util.UUID;

/**
 * A complete, parsed configuration snapshot. A reload builds a new snapshot
 * before it replaces the old one.
 */
public record LoadedConfig(
        PluginSettings settings,
        List<BossBarDefinition> bossBars,
        List<ActionBarDefinition> actionBars,
        List<String> warnings
) {

    public LoadedConfig {
        bossBars = List.copyOf(bossBars);
        actionBars = List.copyOf(actionBars);
        warnings = List.copyOf(warnings);
    }

    public void clearCachedCondition(UUID playerId) {
        for (BossBarDefinition bossBar : bossBars) {
            bossBar.clearCache(playerId);
        }
        for (ActionBarDefinition actionBar : actionBars) {
            actionBar.clearCache(playerId);
        }
    }
}

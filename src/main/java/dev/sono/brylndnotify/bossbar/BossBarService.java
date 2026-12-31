package dev.sono.brylndnotify.bossbar;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import dev.sono.brylndnotify.BrylndNotifyPlugin;
import dev.sono.brylndnotify.config.BossBarDefinition;
import dev.sono.brylndnotify.config.TextEntry;
import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Shows configurable boss bars with Paper's native Adventure boss bar API.
 * Each eligible boss bar is shown and independently rotates its texts.
 *
 * <p>For each player, one API boss bar can replace all config boss bars.
 * The API can also pause the config boss bars without hiding the API boss bar.</p>
 */
public final class BossBarService {

    private final BrylndNotifyPlugin plugin;
    private final TextRenderer textRenderer;
    private final Map<UUID, PlayerBars> players = new HashMap<>();
    private final Map<UUID, ApiBar> apiBars = new HashMap<>();
    private final Set<UUID> paused = new HashSet<>();
    private List<BossBarDefinition> definitions = List.of();

    public BossBarService(BrylndNotifyPlugin plugin, TextRenderer textRenderer) {
        this.plugin = plugin;
        this.textRenderer = textRenderer;
    }

    /**
     * Replaces all config boss bar definitions. Config bars are removed first.
     * API boss bars and pause states stay active.
     */
    public void reload(List<BossBarDefinition> definitions) {
        clearConfigPlayers();
        this.definitions = List.copyOf(definitions);
    }

    public void shutdown() {
        clearConfigPlayers();
        for (Map.Entry<UUID, ApiBar> entry : apiBars.entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player != null) {
                entry.getValue().hide(player);
            }
        }
        apiBars.clear();
        paused.clear();
        this.definitions = List.of();
    }

    public void removePlayer(UUID playerId) {
        players.remove(playerId);
        apiBars.remove(playerId);
        paused.remove(playerId);
    }

    /**
     * Shows or updates the API boss bar of a player. Config boss bars are hidden first.
     */
    public void showApiBossBar(
            Player player,
            Component text,
            float progress,
            BossBar.Color color,
            BossBar.Overlay overlay
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(overlay, "overlay");
        if (!(progress >= 0.0f && progress <= 1.0f)) {
            throw new IllegalArgumentException("progress must be between 0.0 and 1.0");
        }

        UUID playerId = player.getUniqueId();
        ApiBar apiBar = apiBars.get(playerId);
        if (apiBar == null) {
            PlayerBars configBars = players.remove(playerId);
            if (configBars != null) {
                configBars.hideAll(player);
            }
            apiBar = new ApiBar(text, progress, color, overlay);
            apiBars.put(playerId, apiBar);
        } else {
            apiBar.update(text, progress, color, overlay);
        }
        apiBar.show(player);
    }

    /**
     * Removes the API boss bar of a player.
     *
     * @return true if an API boss bar was active
     */
    public boolean clearApiBossBar(Player player) {
        Objects.requireNonNull(player, "player");
        ApiBar apiBar = apiBars.remove(player.getUniqueId());
        if (apiBar == null) {
            return false;
        }
        apiBar.hide(player);
        return true;
    }

    /**
     * Pauses or resumes config boss bars for a player.
     *
     * @return true if the pause state changed
     */
    public boolean setPaused(Player player, boolean pause) {
        UUID playerId = player.getUniqueId();
        if (!pause) {
            return paused.remove(playerId);
        }

        boolean changed = paused.add(playerId);
        PlayerBars configBars = players.remove(playerId);
        if (configBars != null) {
            configBars.hideAll(player);
        }
        return changed;
    }

    public boolean isPaused(UUID playerId) {
        return paused.contains(playerId);
    }

    public boolean hasApiBossBar(UUID playerId) {
        return apiBars.containsKey(playerId);
    }

    /**
     * Removes the API boss bar and resumes config boss bars for a player.
     *
     * @return true if a custom bar or pause state was active
     */
    public boolean resetApi(Player player) {
        UUID playerId = player.getUniqueId();
        boolean changed = paused.remove(playerId);
        ApiBar apiBar = apiBars.remove(playerId);
        if (apiBar != null) {
            apiBar.hide(player);
            changed = true;
        }
        return changed;
    }

    private void clearConfigPlayers() {
        for (Map.Entry<UUID, PlayerBars> entry : players.entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player != null) {
                entry.getValue().hideAll(player);
            }
        }
        players.clear();
    }

    public void tick() {
        if (definitions.isEmpty()) {
            return;
        }
        long now = plugin.currentTick();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            if (apiBars.containsKey(playerId) || paused.contains(playerId)) {
                continue;
            }
            players.computeIfAbsent(playerId, id -> new PlayerBars()).update(player, now);
        }
    }

    private final class PlayerBars {

        private final Map<String, ActiveBar> bars = new LinkedHashMap<>();

        private void update(Player player, long now) {
            Set<String> eligibleIds = new HashSet<>();
            for (BossBarDefinition definition : definitions) {
                if (!definition.conditionsMet(player, now, textRenderer)) {
                    continue;
                }
                eligibleIds.add(definition.id());
                ActiveBar bar = bars.get(definition.id());
                if (bar == null) {
                    bar = new ActiveBar(definition);
                    bars.put(definition.id(), bar);
                }
                bar.update(player, now);
            }

            Iterator<Map.Entry<String, ActiveBar>> iterator = bars.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, ActiveBar> entry = iterator.next();
                if (!eligibleIds.contains(entry.getKey())) {
                    entry.getValue().hide(player);
                    iterator.remove();
                }
            }
        }

        private void hideAll(Player player) {
            for (ActiveBar bar : bars.values()) {
                bar.hide(player);
            }
            bars.clear();
        }
    }

    private static final class ApiBar {

        private final BossBar bar;
        private boolean visible;

        private ApiBar(Component text, float progress, BossBar.Color color, BossBar.Overlay overlay) {
            this.bar = BossBar.bossBar(text, progress, color, overlay);
        }

        private void update(Component text, float progress, BossBar.Color color, BossBar.Overlay overlay) {
            bar.name(text).progress(progress).color(color).overlay(overlay);
        }

        private void show(Player player) {
            if (!visible) {
                player.showBossBar(bar);
                visible = true;
            }
        }

        private void hide(Player player) {
            if (visible) {
                player.hideBossBar(bar);
                visible = false;
            }
        }
    }

    private final class ActiveBar {

        private static final int RETRY_TICKS = 20;

        private final BossBarDefinition definition;
        private final BossBar bar;
        private int index = -1;
        private int ticksLeft;
        private int retryTicks;
        private int refreshTicks;
        private boolean visible;

        private ActiveBar(BossBarDefinition definition) {
            this.definition = definition;
            this.bar = BossBar.bossBar(
                    Component.empty(),
                    definition.progress(),
                    definition.color(),
                    definition.overlay()
            );
        }

        private void update(Player player, long now) {
            boolean render = false;

            if (index == -1) {
                if (retryTicks > 0) {
                    retryTicks--;
                    if (retryTicks > 0) {
                        return;
                    }
                }
                int next = findNextEligible(player, now, 0);
                if (next == -1) {
                    retryTicks = RETRY_TICKS;
                    hide(player);
                    return;
                }
                activate(next);
                render = true;
            } else {
                TextEntry current = definition.texts().get(index);
                if (!current.conditionsMet(player, now, textRenderer)) {
                    int next = findNextEligible(player, now, index + 1);
                    if (next == -1) {
                        stopWithoutText(player);
                        return;
                    }
                    activate(next);
                    render = true;
                } else if (!current.isSticky()) {
                    ticksLeft--;
                    if (ticksLeft <= 0) {
                        int next = findNextEligible(player, now, index + 1);
                        if (next == -1) {
                            stopWithoutText(player);
                            return;
                        }
                        activate(next);
                        render = true;
                    }
                }
            }

            if (!render) {
                refreshTicks--;
                if (refreshTicks <= 0) {
                    refreshTicks = plugin.settings().bossBarTextRefreshTicks();
                    render = true;
                }
            }

            if (render) {
                TextEntry currentEntry = definition.texts().get(index);
                bar.name(textRenderer.render(player, currentEntry.text(), currentEntry.background()));
            }
            if (!visible) {
                player.showBossBar(bar);
                visible = true;
            }
        }

        private void activate(int nextIndex) {
            index = nextIndex;
            ticksLeft = definition.texts().get(nextIndex).duration();
            refreshTicks = plugin.settings().bossBarTextRefreshTicks();
            retryTicks = 0;
        }

        private void stopWithoutText(Player player) {
            index = -1;
            ticksLeft = 0;
            refreshTicks = 0;
            retryTicks = RETRY_TICKS;
            hide(player);
        }

        private int findNextEligible(Player player, long now, int startIndex) {
            List<TextEntry> texts = definition.texts();
            int size = texts.size();
            for (int offset = 0; offset < size; offset++) {
                int candidate = Math.floorMod(startIndex + offset, size);
                if (texts.get(candidate).conditionsMet(player, now, textRenderer)) {
                    return candidate;
                }
            }
            return -1;
        }

        private void hide(Player player) {
            if (visible) {
                player.hideBossBar(bar);
                visible = false;
            }
        }
    }
}

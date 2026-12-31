package dev.sono.brylndnotify.actionbar;

import net.kyori.adventure.text.Component;
import dev.sono.brylndnotify.BrylndNotifyPlugin;
import dev.sono.brylndnotify.config.ActionBarDefinition;
import dev.sono.brylndnotify.config.TextEntry;
import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Shows the first matching action bar to each player with Paper's native
 * {@link Player#sendActionBar(Component)} API. It also rotates texts and
 * re-sends the current text to recover from external action bar messages.
 *
 * <p>For each player, one API action bar can replace the config action bar.
 * The API can also pause the config action bar without hiding the API action bar.</p>
 */
public final class ActionBarService {

    private static final int RETRY_TICKS = 20;

    private final BrylndNotifyPlugin plugin;
    private final TextRenderer textRenderer;
    private final Map<UUID, PlayerState> players = new HashMap<>();
    private final Map<UUID, ApiBar> apiBars = new HashMap<>();
    private final Set<UUID> paused = new HashSet<>();
    private List<ActionBarDefinition> definitions = List.of();

    public ActionBarService(BrylndNotifyPlugin plugin, TextRenderer textRenderer) {
        this.plugin = plugin;
        this.textRenderer = textRenderer;
    }

    /**
     * Replaces all config action bar definitions. Config action bars are cleared first.
     * API action bars and pause states stay active.
     */
    public void reload(List<ActionBarDefinition> definitions) {
        clearConfigPlayers();
        this.definitions = List.copyOf(definitions);
    }

    public void shutdown() {
        clearConfigPlayers();
        for (Map.Entry<UUID, ApiBar> entry : apiBars.entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player != null) {
                entry.getValue().clear(player);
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

    private void clearConfigPlayers() {
        for (Map.Entry<UUID, PlayerState> entry : players.entrySet()) {
            if (entry.getValue().showing) {
                Player player = plugin.getServer().getPlayer(entry.getKey());
                if (player != null) {
                    player.sendActionBar(Component.empty());
                }
            }
        }
        players.clear();
    }

    /**
     * Shows or updates the API action bar of a player. The config action bar is cleared first.
     */
    public void showApiActionBar(Player player, Component text) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(text, "text");

        UUID playerId = player.getUniqueId();
        PlayerState configState = players.remove(playerId);
        if (configState != null) {
            configState.clear(player);
        }

        ApiBar apiBar = apiBars.get(playerId);
        if (apiBar == null) {
            apiBar = new ApiBar();
            apiBars.put(playerId, apiBar);
        }
        apiBar.show(player, text, plugin.settings().actionBarResendTicks());
    }

    /**
     * Removes the API action bar of a player and clears it from the screen.
     *
     * @return true if an API action bar was active
     */
    public boolean clearApiActionBar(Player player) {
        Objects.requireNonNull(player, "player");
        ApiBar apiBar = apiBars.remove(player.getUniqueId());
        if (apiBar == null) {
            return false;
        }
        apiBar.clear(player);
        return true;
    }

    /**
     * Pauses or resumes the config action bar for a player.
     *
     * @return true if the pause state changed
     */
    public boolean setPaused(Player player, boolean pause) {
        UUID playerId = player.getUniqueId();
        if (!pause) {
            return paused.remove(playerId);
        }

        boolean changed = paused.add(playerId);
        PlayerState configState = players.remove(playerId);
        if (configState != null) {
            configState.clear(player);
        }
        return changed;
    }

    public boolean isPaused(UUID playerId) {
        return paused.contains(playerId);
    }

    public boolean hasApiActionBar(UUID playerId) {
        return apiBars.containsKey(playerId);
    }

    /**
     * Removes the API action bar and resumes the config action bar for a player.
     *
     * @return true if a custom bar or pause state was active
     */
    public boolean resetApi(Player player) {
        UUID playerId = player.getUniqueId();
        boolean changed = paused.remove(playerId);
        ApiBar apiBar = apiBars.remove(playerId);
        if (apiBar != null) {
            apiBar.clear(player);
            changed = true;
        }
        return changed;
    }

    public void tick() {
        if (apiBars.isEmpty() && definitions.isEmpty()) {
            return;
        }
        long now = plugin.currentTick();
        int resendTicks = plugin.settings().actionBarResendTicks();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            ApiBar apiBar = apiBars.get(playerId);
            if (apiBar != null) {
                apiBar.tick(player, resendTicks);
                continue;
            }
            if (paused.contains(playerId) || definitions.isEmpty()) {
                continue;
            }
            players.computeIfAbsent(playerId, id -> new PlayerState()).update(player, now);
        }
    }

    /**
     * An action bar set through the API. It stays on screen until it is cleared or
     * the player leaves. The resend setting controls how it recovers from other messages.
     */
    private static final class ApiBar {

        private Component text;
        private int heartbeatTicks;
        private boolean showing;

        private void show(Player player, Component text, int resendTicks) {
            this.text = text;
            player.sendActionBar(text);
            showing = true;
            heartbeatTicks = resendTicks;
        }

        private void tick(Player player, int resendTicks) {
            if (!showing || resendTicks <= 0) {
                return;
            }
            heartbeatTicks--;
            if (heartbeatTicks <= 0) {
                player.sendActionBar(text);
                heartbeatTicks = resendTicks;
            }
        }

        private void clear(Player player) {
            if (showing) {
                player.sendActionBar(Component.empty());
            }
            text = null;
            heartbeatTicks = 0;
            showing = false;
        }
    }

    private final class PlayerState {

        private ActionBarDefinition definition;
        private int index = -1;
        private int ticksLeft;
        private int retryTicks;
        private int refreshTicks;
        private int heartbeatTicks;
        private Component latest;
        private Component lastSent;
        private boolean showing;

        private void update(Player player, long now) {
            ActionBarDefinition selected = null;
            for (ActionBarDefinition candidate : definitions) {
                if (candidate.conditionsMet(player, now, textRenderer)) {
                    selected = candidate;
                    break;
                }
            }

            if (selected == null) {
                clear(player);
                definition = null;
                index = -1;
                ticksLeft = 0;
                retryTicks = 0;
                refreshTicks = 0;
                heartbeatTicks = 0;
                return;
            }

            if (selected != definition) {
                definition = selected;
                index = -1;
                ticksLeft = 0;
                retryTicks = 0;
                refreshTicks = 0;
                heartbeatTicks = 0;
                latest = null;
                lastSent = null;
            }

            boolean activated = false;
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
                    clear(player);
                    return;
                }
                activate(next);
                activated = true;
            } else {
                TextEntry current = definition.texts().get(index);
                if (!current.conditionsMet(player, now, textRenderer)) {
                    int next = findNextEligible(player, now, index + 1);
                    if (next == -1) {
                        stopWithoutText(player);
                        return;
                    }
                    activate(next);
                    activated = true;
                } else if (!current.isSticky()) {
                    ticksLeft--;
                    if (ticksLeft <= 0) {
                        int next = findNextEligible(player, now, index + 1);
                        if (next == -1) {
                            stopWithoutText(player);
                            return;
                        }
                        activate(next);
                        activated = true;
                    }
                }
            }

            if (activated) {
                TextEntry currentEntry = definition.texts().get(index);
                latest = textRenderer.render(player, currentEntry.text(), currentEntry.background());
                refreshTicks = plugin.settings().actionBarTextRefreshTicks();
            } else {
                refreshTicks--;
                if (refreshTicks <= 0) {
                    refreshTicks = plugin.settings().actionBarTextRefreshTicks();
                    TextEntry currentEntry = definition.texts().get(index);
                latest = textRenderer.render(player, currentEntry.text(), currentEntry.background());
                }
            }

            if (latest == null) {
                return;
            }

            if (heartbeatTicks > 0) {
                heartbeatTicks--;
            }
            int resendTicks = plugin.settings().actionBarResendTicks();
            boolean changed = lastSent == null || !latest.equals(lastSent);
            boolean resendDue = resendTicks > 0 && heartbeatTicks <= 0;
            if (changed || resendDue) {
                player.sendActionBar(latest);
                lastSent = latest;
                showing = true;
                heartbeatTicks = resendTicks;
            }
        }

        private void activate(int nextIndex) {
            index = nextIndex;
            ticksLeft = definition.texts().get(nextIndex).duration();
            refreshTicks = plugin.settings().actionBarTextRefreshTicks();
            retryTicks = 0;
        }

        private void stopWithoutText(Player player) {
            index = -1;
            ticksLeft = 0;
            refreshTicks = 0;
            retryTicks = RETRY_TICKS;
            clear(player);
        }

        /**
         * Clears the custom action bar once. Repeated calls are free.
         */
        private void clear(Player player) {
            if (showing) {
                player.sendActionBar(Component.empty());
            }
            showing = false;
            latest = null;
            lastSent = null;
            heartbeatTicks = 0;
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
    }
}

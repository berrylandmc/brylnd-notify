package dev.sono.brylndnotify.api;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Public API for brylnd-notify.
 *
 * <p>Other plugins can use this API to show a custom boss bar or action bar to a player,
 * or to pause the displays from the config files. Get the API with {@link #get()}.</p>
 *
 * <p>Custom displays are overrides. They replace the config displays for that player.
 * An override stays active until it is cleared, {@link #reset(Player)} is called, or the
 * player leaves the server. After an override is cleared, the config displays return on
 * the next tick.</p>
 *
 * <p>Call these methods from the server thread. Methods that change a player's displays
 * require an online player.</p>
 */
public interface BrylndNotifyApi {

    /**
     * Gets the API of the running plugin.
     *
     * @return the API
     * @throws IllegalStateException if brylnd-notify is not enabled
     */
    static BrylndNotifyApi get() {
        BrylndNotifyApi api = Bukkit.getServicesManager().load(BrylndNotifyApi.class);
        if (api == null) {
            throw new IllegalStateException("brylnd-notify is not enabled");
        }
        return api;
    }

    /**
     * Shows one custom boss bar to a player. This replaces all config boss bars for
     * that player. A second call updates the same bar.
     *
     * @param player the online player
     * @param text the boss bar text, used as given
     * @param progress the fill amount, from 0.0 (empty) to 1.0 (full)
     * @param color the bar color
     * @param overlay the bar overlay
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the player is offline or progress is outside 0.0 to 1.0
     */
    void showBossBar(Player player, Component text, float progress, BossBar.Color color, BossBar.Overlay overlay);

    /**
     * Shows one custom boss bar with full progress, yellow color, and progress overlay.
     * This replaces all config boss bars for that player.
     *
     * @param player the online player
     * @param text the boss bar text, used as given
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the player is offline
     */
    default void showBossBar(Player player, Component text) {
        showBossBar(player, text, 1.0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
    }

    /**
     * Removes the custom boss bar and gives control back to the config boss bars.
     * When the config displays are paused, no config boss bar is shown.
     *
     * @param player the online player
     * @return true if a custom boss bar was active
     * @throws NullPointerException if the player is null
     * @throws IllegalArgumentException if the player is offline
     */
    boolean clearBossBar(Player player);

    /**
     * Shows a custom action bar to a player. This replaces the config action bar for
     * that player. A second call updates the same action bar.
     *
     * <p>The action bar is re-sent after {@code actionbars.resend-ticks} in config.yml,
     * like a config action bar.</p>
     *
     * @param player the online player
     * @param text the action bar text, used as given
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the player is offline
     */
    void showActionBar(Player player, Component text);

    /**
     * Removes the custom action bar and gives control back to the config action bars.
     * When the config displays are paused, no config action bar is shown.
     *
     * @param player the online player
     * @return true if a custom action bar was active
     * @throws NullPointerException if the player is null
     * @throws IllegalArgumentException if the player is offline
     */
    boolean clearActionBar(Player player);

    /**
     * Pauses or resumes the displays from the config files for one player.
     * When paused, config boss bars and action bars are hidden. Custom displays set
     * through this API stay visible. New players start unpaused.
     *
     * <p>This setting is shared by all plugins. The last call wins.</p>
     *
     * @param player the online player
     * @param paused true to pause config displays, false to resume them
     * @throws NullPointerException if the player is null
     * @throws IllegalArgumentException if the player is offline
     */
    void setPaused(Player player, boolean paused);

    /**
     * Checks if the config displays are paused for a player.
     *
     * @param player the player
     * @return true if the config displays are paused
     * @throws NullPointerException if the player is null
     */
    boolean isPaused(Player player);

    /**
     * Removes all custom displays for a player and resumes the config displays.
     * This clears the pause state and both overrides. It is safe to call when nothing
     * is set.
     *
     * @param player the online player
     * @throws NullPointerException if the player is null
     * @throws IllegalArgumentException if the player is offline
     */
    void reset(Player player);

    /**
     * Checks if a custom boss bar is active for a player.
     *
     * @param player the player
     * @return true if a custom boss bar is active
     * @throws NullPointerException if the player is null
     */
    boolean hasBossBarOverride(Player player);

    /**
     * Checks if a custom action bar is active for a player.
     *
     * @param player the player
     * @return true if a custom action bar is active
     * @throws NullPointerException if the player is null
     */
    boolean hasActionBarOverride(Player player);
}

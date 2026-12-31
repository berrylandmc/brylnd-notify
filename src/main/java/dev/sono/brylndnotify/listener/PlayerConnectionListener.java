package dev.sono.brylndnotify.listener;

import dev.sono.brylndnotify.BrylndNotifyPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Removes per-player display state when a player leaves.
 */
public final class PlayerConnectionListener implements Listener {

    private final BrylndNotifyPlugin plugin;

    public PlayerConnectionListener(BrylndNotifyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.handleQuit(event.getPlayer().getUniqueId());
    }
}

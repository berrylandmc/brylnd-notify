package dev.sono.brylndnotify.integration;

import dev.sono.brylndnotify.actionbar.ActionBarService;
import dev.sono.brylndnotify.api.BrylndNotifyApi;
import dev.sono.brylndnotify.bossbar.BossBarService;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Default {@link BrylndNotifyApi} implementation. It passes all work to the display services.
 */
public final class BrylndNotifyApiImpl implements BrylndNotifyApi {

    private final BossBarService bossBars;
    private final ActionBarService actionBars;

    public BrylndNotifyApiImpl(BossBarService bossBars, ActionBarService actionBars) {
        this.bossBars = bossBars;
        this.actionBars = actionBars;
    }

    @Override
    public void showBossBar(Player player, Component text, float progress, BossBar.Color color, BossBar.Overlay overlay) {
        bossBars.showApiBossBar(requireOnline(player), text, progress, color, overlay);
    }

    @Override
    public boolean clearBossBar(Player player) {
        return bossBars.clearApiBossBar(requireOnline(player));
    }

    @Override
    public void showActionBar(Player player, Component text) {
        actionBars.showApiActionBar(requireOnline(player), text);
    }

    @Override
    public boolean clearActionBar(Player player) {
        return actionBars.clearApiActionBar(requireOnline(player));
    }

    @Override
    public void setPaused(Player player, boolean paused) {
        Player online = requireOnline(player);
        bossBars.setPaused(online, paused);
        actionBars.setPaused(online, paused);
    }

    @Override
    public boolean isPaused(Player player) {
        Objects.requireNonNull(player, "player");
        return bossBars.isPaused(player.getUniqueId()) && actionBars.isPaused(player.getUniqueId());
    }

    @Override
    public void reset(Player player) {
        Player online = requireOnline(player);
        bossBars.resetApi(online);
        actionBars.resetApi(online);
    }

    @Override
    public boolean hasBossBarOverride(Player player) {
        Objects.requireNonNull(player, "player");
        return bossBars.hasApiBossBar(player.getUniqueId());
    }

    @Override
    public boolean hasActionBarOverride(Player player) {
        Objects.requireNonNull(player, "player");
        return actionBars.hasApiActionBar(player.getUniqueId());
    }

    private static Player requireOnline(Player player) {
        Objects.requireNonNull(player, "player");
        if (!player.isOnline()) {
            throw new IllegalArgumentException("player must be online");
        }
        return player;
    }
}

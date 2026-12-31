package dev.sono.brylndnotify.placeholder;

import dev.sono.brylndnotify.BrylndNotifyPlugin;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/**
 * Optional PlaceholderAPI bridge. Reflection is used so the plugin still loads
 * and works when PlaceholderAPI is not installed.
 */
public final class PlaceholderApiHook {

    private final BrylndNotifyPlugin plugin;
    private final Method setPlaceholders;

    private PlaceholderApiHook(BrylndNotifyPlugin plugin, Method setPlaceholders) {
        this.plugin = plugin;
        this.setPlaceholders = setPlaceholders;
    }

    /**
     * @return a hook, or null when PlaceholderAPI is not installed or cannot be used
     */
    public static PlaceholderApiHook detect(BrylndNotifyPlugin plugin) {
        if (plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return null;
        }
        try {
            Class<?> api = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method method = api.getMethod("setPlaceholders", OfflinePlayer.class, String.class);
            return new PlaceholderApiHook(plugin, method);
        } catch (ReflectiveOperationException | LinkageError e) {
            plugin.getSLF4JLogger().warn("PlaceholderAPI is installed but could not be hooked: {}", e.getMessage());
            return null;
        }
    }

    public String apply(Player player, String input) {
        try {
            Object result = setPlaceholders.invoke(null, player, input);
            return result instanceof String text ? text : input;
        } catch (ReflectiveOperationException | RuntimeException e) {
            plugin.debug("PlaceholderAPI failed to resolve placeholders: " + e.getMessage());
            return input;
        }
    }
}

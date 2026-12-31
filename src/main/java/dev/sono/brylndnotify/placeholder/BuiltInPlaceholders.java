package dev.sono.brylndnotify.placeholder;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Small set of built-in placeholders that work without any expansion plugin.
 * Unknown placeholders are left untouched so PlaceholderAPI can resolve them.
 */
public final class BuiltInPlaceholders {

    private static final Pattern TOKEN = Pattern.compile("%([A-Za-z0-9_]+)%");

    private BuiltInPlaceholders() {
    }

    public static String apply(Player player, String input) {
        if (input.indexOf('%') < 0) {
            return input;
        }
        Matcher matcher = TOKEN.matcher(input);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            String replacement = value(player, matcher.group(1).toLowerCase(Locale.ROOT));
            if (replacement == null) {
                replacement = matcher.group();
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(builder);
        return builder.toString();
    }

    private static String value(Player player, String key) {
        return switch (key) {
            case "player", "player_name" -> player.getName();
            case "displayname", "player_displayname" -> MiniMessage.miniMessage().serialize(player.displayName());
            case "world", "player_world" -> player.getWorld().getName();
            case "ping", "player_ping" -> Integer.toString(player.getPing());
            case "health", "player_health" -> format("%.1f", player.getHealth());
            case "max_health", "player_max_health" -> format("%.1f", maxHealth(player));
            case "food", "player_food" -> Integer.toString(player.getFoodLevel());
            case "level", "player_level" -> Integer.toString(player.getLevel());
            case "online", "server_online" -> Integer.toString(player.getServer().getOnlinePlayers().size());
            case "max_players", "server_max_players" -> Integer.toString(player.getServer().getMaxPlayers());
            case "tps", "server_tps" -> format("%.2f", player.getServer().getTPS()[0]);
            default -> null;
        };
    }

    private static double maxHealth(Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0 : attribute.getValue();
    }

    private static String format(String pattern, double value) {
        return String.format(Locale.ROOT, pattern, value);
    }
}

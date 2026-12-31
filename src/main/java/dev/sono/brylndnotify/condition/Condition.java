package dev.sono.brylndnotify.condition;

import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A configurable condition that decides if a display is shown to a player.
 * Results are cached per player for the condition's refresh interval.
 */
public final class Condition {

    private enum Kind {
        PERMISSION,
        WORLD,
        GAMEMODE,
        PLACEHOLDER
    }

    private final Kind kind;
    private final List<String> values;
    private final List<GameMode> gameModes;
    private final String placeholder;
    private final PlaceholderOperator operator;
    private final String expected;
    private final boolean negate;
    private final int refreshTicks;
    private final Map<UUID, CachedResult> cache = new HashMap<>();

    private Condition(
            Kind kind,
            List<String> values,
            List<GameMode> gameModes,
            String placeholder,
            PlaceholderOperator operator,
            String expected,
            boolean negate,
            int refreshTicks
    ) {
        this.kind = kind;
        this.values = values == null ? List.of() : List.copyOf(values);
        this.gameModes = gameModes == null ? List.of() : List.copyOf(gameModes);
        this.placeholder = placeholder;
        this.operator = operator;
        this.expected = expected;
        this.negate = negate;
        this.refreshTicks = refreshTicks;
    }

    public static Condition permission(Collection<String> permissions, boolean negate, int refreshTicks) {
        return new Condition(Kind.PERMISSION, List.copyOf(permissions), null, null, null, null, negate, refreshTicks);
    }

    public static Condition world(Collection<String> worlds, boolean negate, int refreshTicks) {
        return new Condition(Kind.WORLD, List.copyOf(worlds), null, null, null, null, negate, refreshTicks);
    }

    public static Condition gameMode(Collection<GameMode> gameModes, boolean negate, int refreshTicks) {
        return new Condition(Kind.GAMEMODE, null, List.copyOf(gameModes), null, null, null, negate, refreshTicks);
    }

    public static Condition placeholder(
            String placeholder,
            PlaceholderOperator operator,
            String expected,
            boolean negate,
            int refreshTicks
    ) {
        return new Condition(Kind.PLACEHOLDER, null, null, placeholder, operator, expected, negate, refreshTicks);
    }

    public boolean test(Player player, long currentTick, TextRenderer renderer) {
        UUID playerId = player.getUniqueId();
        CachedResult cached = cache.get(playerId);
        if (cached != null && currentTick < cached.expiresAt()) {
            return cached.result();
        }
        boolean result = evaluate(player, renderer);
        cache.put(playerId, new CachedResult(result, currentTick + refreshTicks));
        return result;
    }

    private boolean evaluate(Player player, TextRenderer renderer) {
        boolean result = switch (kind) {
            case PERMISSION -> {
                boolean all = true;
                for (String permission : values) {
                    if (!player.hasPermission(permission)) {
                        all = false;
                        break;
                    }
                }
                yield all;
            }
            case WORLD -> {
                String worldName = player.getWorld().getName();
                boolean any = false;
                for (String world : values) {
                    if (world.equalsIgnoreCase(worldName)) {
                        any = true;
                        break;
                    }
                }
                yield any;
            }
            case GAMEMODE -> gameModes.contains(player.getGameMode());
            case PLACEHOLDER -> {
                String actual = renderer.resolvePlaceholders(player, placeholder).trim();
                yield operator.matches(actual, expected);
            }
        };
        return negate != result;
    }

    public void clearCache(UUID playerId) {
        cache.remove(playerId);
    }

    private record CachedResult(boolean result, long expiresAt) {
    }
}

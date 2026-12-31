package dev.sono.brylndnotify.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import dev.sono.brylndnotify.BrylndNotifyPlugin;
import dev.sono.brylndnotify.config.PluginSettings;
import dev.sono.brylndnotify.placeholder.BuiltInPlaceholders;
import dev.sono.brylndnotify.background.Background;
import dev.sono.brylndnotify.background.FontWidths;
import dev.sono.brylndnotify.placeholder.PlaceholderApiHook;
import org.bukkit.entity.Player;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves placeholders, converts optional legacy color codes, and parses MiniMessage.
 */
public final class TextRenderer {

    private static final Pattern LEGACY_CODE = Pattern.compile("&#([0-9a-fA-F]{6})|&([0-9a-fA-Fk-oK-OR])");

    private final BrylndNotifyPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final PlaceholderApiHook placeholderApi;
    private volatile boolean legacyColorCodes;

    public TextRenderer(BrylndNotifyPlugin plugin) {
        this.plugin = plugin;
        this.placeholderApi = PlaceholderApiHook.detect(plugin);
    }

    public void updateSettings(PluginSettings settings) {
        this.legacyColorCodes = settings.legacyColorCodes();
    }

    /**
     * Renders text for one player: built-in placeholders, PlaceholderAPI, legacy colors, MiniMessage.
     */
    public Component render(Player player, String template) {
        return render(player, template, null);
    }

    /**
     * Renders text for one player, optionally wrapping it with a background image
     * from the resource pack when {@code backgroundId} is not null.
     */
    public Component render(Player player, String template, String backgroundId) {
        String resolved = resolvePlaceholders(player, template);
        Background background = null;
        if (backgroundId != null && plugin.backgroundManager() != null) {
            background = plugin.backgroundManager().backgroundById(backgroundId);
        }
        if (background == null) {
            return parse(resolved);
        }
        String plain = stripTags(resolved);
        int advance = FontWidths.widthOf(plain);
        float leftMargin = 1f;
        float rightMargin = 1f;
        String prefix = background.createImagePrefix(advance, leftMargin, rightMargin);
        String suffix = background.createImageSuffix(advance, leftMargin, rightMargin);
        PluginSettings s = plugin.settings();
        String ns = (s == null) ? "nameplates" : s.resourcePackNamespace();
        String fn = (s == null) ? "default" : s.resourcePackFont();
        String font = ns + ":" + fn;
        String prefixWrapped = "<font:" + font + "><#F0F0F0><shadow:#00000000>" + prefix + "</shadow></#F0F0F0></font>";
        String suffixWrapped = "<font:" + font + "><#F0F0F0><shadow:#00000000>" + suffix + "</shadow></#F0F0F0></font>";
        String wrapped = prefixWrapped + resolved + suffixWrapped;
        return parse(wrapped);
    }

    private String stripTags(String input) {
        if (input == null) return "";
        String noTags = input.replaceAll("<[^>]*>", "");
        // strip legacy color codes
        noTags = noTags.replaceAll("&#[0-9a-fA-F]{6}", "");
        noTags = noTags.replaceAll("&[0-9a-fA-Fk-oK-OR]", "");
        return noTags;
    }

    /**
     * Resolves built-in placeholders and PlaceholderAPI placeholders without parsing formatting.
     */
    public String resolvePlaceholders(Player player, String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String result = BuiltInPlaceholders.apply(player, input);
        if (placeholderApi != null && result.indexOf('%') >= 0) {
            result = placeholderApi.apply(player, result);
        }
        return result;
    }

    /**
     * Parses already resolved text as MiniMessage.
     */
    public Component parse(String raw) {
        String converted = legacyColorCodes ? convertLegacy(raw) : raw;
        try {
            return miniMessage.deserialize(converted);
        } catch (RuntimeException e) {
            plugin.debug("Could not parse text as MiniMessage: " + raw + " (" + e.getMessage() + ")");
            return Component.text(raw);
        }
    }

    /**
     * Parses config messages that contain custom MiniMessage tags supplied by the resolver.
     */
    public Component renderStatic(String raw, TagResolver resolver) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        String converted = legacyColorCodes ? convertLegacy(raw) : raw;
        try {
            return miniMessage.deserialize(converted, resolver);
        } catch (RuntimeException e) {
            plugin.debug("Could not parse message as MiniMessage: " + raw + " (" + e.getMessage() + ")");
            return Component.text(raw);
        }
    }

    /**
     * Converts legacy '&amp;' codes to MiniMessage tags. Hex codes use the form &amp;#rrggbb.
     */
    public static String convertLegacy(String input) {
        Matcher matcher = LEGACY_CODE.matcher(input);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            String replacement;
            if (matcher.group(1) != null) {
                replacement = "<#" + matcher.group(1) + ">";
            } else {
                replacement = switch (Character.toLowerCase(matcher.group(2).charAt(0))) {
                    case '0' -> "<black>";
                    case '1' -> "<dark_blue>";
                    case '2' -> "<dark_green>";
                    case '3' -> "<dark_aqua>";
                    case '4' -> "<dark_red>";
                    case '5' -> "<dark_purple>";
                    case '6' -> "<gold>";
                    case '7' -> "<gray>";
                    case '8' -> "<dark_gray>";
                    case '9' -> "<blue>";
                    case 'a' -> "<green>";
                    case 'b' -> "<aqua>";
                    case 'c' -> "<red>";
                    case 'd' -> "<light_purple>";
                    case 'e' -> "<yellow>";
                    case 'f' -> "<white>";
                    case 'k' -> "<obfuscated>";
                    case 'l' -> "<bold>";
                    case 'm' -> "<strikethrough>";
                    case 'n' -> "<underlined>";
                    case 'o' -> "<italic>";
                    case 'r' -> "<reset>";
                    default -> matcher.group();
                };
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(builder);
        return builder.toString();
    }
}

package dev.sono.brylndnotify.config;

import net.kyori.adventure.bossbar.BossBar;
import dev.sono.brylndnotify.BrylndNotifyPlugin;
import dev.sono.brylndnotify.condition.Condition;
import dev.sono.brylndnotify.condition.PlaceholderOperator;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads and validates config.yml, configs/bossbars.yml, and configs/actionbars.yml.
 * Invalid entries are skipped with a warning. A YAML syntax error or a missing
 * file throws, so a reload keeps the previous working configuration.
 */
public final class ConfigLoader {

    private final Path dataFolder;

    public ConfigLoader(BrylndNotifyPlugin plugin) {
        this.dataFolder = plugin.getDataFolder().toPath();
    }

    public LoadedConfig load() throws ConfigException {
        List<String> warnings = new ArrayList<>();
        YamlConfiguration root = loadYaml("config.yml");
        PluginSettings settings = parseSettings(root, warnings);

        List<BossBarDefinition> bossBars = List.of();
        if (settings.bossBarsEnabled()) {
            bossBars = parseBossBars(loadYaml("configs/bossbars.yml"), settings, warnings);
        }

        List<ActionBarDefinition> actionBars = List.of();
        if (settings.actionBarsEnabled()) {
            actionBars = parseActionBars(loadYaml("configs/actionbars.yml"), settings, warnings);
        }

        return new LoadedConfig(settings, bossBars, actionBars, warnings);
    }

    private YamlConfiguration loadYaml(String relativePath) throws ConfigException {
        Path file = dataFolder.resolve(relativePath);
        if (!Files.isRegularFile(file)) {
            throw new ConfigException(relativePath + " is missing");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            yaml.load(reader);
        } catch (IOException e) {
            throw new ConfigException("Could not read " + relativePath + ": " + e.getMessage(), e);
        } catch (InvalidConfigurationException e) {
            throw new ConfigException("Invalid YAML in " + relativePath + ": " + e.getMessage(), e);
        }
        return yaml;
    }

    private PluginSettings parseSettings(ConfigurationSection root, List<String> warnings) {
        int configVersion = intValue(root, "config-version", PluginSettings.CURRENT_CONFIG_VERSION, 1, "config.yml", warnings);
        if (configVersion != PluginSettings.CURRENT_CONFIG_VERSION) {
            warnings.add("config.yml: config-version is " + configVersion + " but this plugin expects "
                    + PluginSettings.CURRENT_CONFIG_VERSION + ". Check for new or changed options.");
        }

        boolean debug = booleanValue(root, "debug", false, "config.yml.debug", warnings);

        ConfigurationSection modules = section(root, "modules", "config.yml.modules", warnings);
        boolean bossBarsEnabled = booleanValue(modules, "bossbars", true, "config.yml.modules.bossbars", warnings);
        boolean actionBarsEnabled = booleanValue(modules, "actionbars", true, "config.yml.modules.actionbars", warnings);

        ConfigurationSection bossBars = section(root, "bossbars", "config.yml.bossbars", warnings);
        int bossBarConditionTicks = intValue(bossBars, "condition-refresh-ticks", 10, 1, "config.yml.bossbars.condition-refresh-ticks", warnings);
        int bossBarTextTicks = intValue(bossBars, "placeholder-refresh-ticks", 20, 1, "config.yml.bossbars.placeholder-refresh-ticks", warnings);

        ConfigurationSection actionBars = section(root, "actionbars", "config.yml.actionbars", warnings);
        int actionBarConditionTicks = intValue(actionBars, "condition-refresh-ticks", 10, 1, "config.yml.actionbars.condition-refresh-ticks", warnings);
        int actionBarTextTicks = intValue(actionBars, "placeholder-refresh-ticks", 10, 1, "config.yml.actionbars.placeholder-refresh-ticks", warnings);
        int actionBarResendTicks = intValue(actionBars, "resend-ticks", 40, 0, "config.yml.actionbars.resend-ticks", warnings);

        ConfigurationSection text = section(root, "text", "config.yml.text", warnings);
        boolean legacyColorCodes = booleanValue(text, "legacy-color-codes", true, "config.yml.text.legacy-color-codes", warnings);

        ConfigurationSection rp = section(root, "resource-pack", "config.yml.resource-pack", warnings);
        boolean rpDisable = booleanValue(rp, "disable-generation-on-start", false, "config.yml.resource-pack.disable-generation-on-start", warnings);
        String rpNamespace = stringValue(rp, "namespace", "nameplates", "config.yml.resource-pack.namespace", warnings);
        String rpFont = stringValue(rp, "font", "default", "config.yml.resource-pack.font", warnings);
        String rpColor = stringValue(rp, "transparent-bossbar-color", "YELLOW", "config.yml.resource-pack.transparent-bossbar-color", warnings);

        ConfigurationSection messages = section(root, "messages", "config.yml.messages", warnings);
        PluginSettings.Messages defaults = PluginSettings.DEFAULT_MESSAGES;
        PluginSettings.Messages loadedMessages = new PluginSettings.Messages(
                stringValue(messages, "prefix", defaults.prefix(), "config.yml.messages.prefix", warnings),
                stringValue(messages, "reloaded", defaults.reloaded(), "config.yml.messages.reloaded", warnings),
                stringValue(messages, "reload-failed", defaults.reloadFailed(), "config.yml.messages.reload-failed", warnings),
                stringValue(messages, "no-permission", defaults.noPermission(), "config.yml.messages.no-permission", warnings),
                stringValue(messages, "usage", defaults.usage(), "config.yml.messages.usage", warnings)
        );

        return new PluginSettings(
                configVersion,
                debug,
                bossBarsEnabled,
                actionBarsEnabled,
                bossBarConditionTicks,
                bossBarTextTicks,
                actionBarConditionTicks,
                actionBarTextTicks,
                actionBarResendTicks,
                legacyColorCodes,
                loadedMessages,
                rpDisable,
                rpNamespace,
                rpFont,
                rpColor
        );
    }

    private List<BossBarDefinition> parseBossBars(
            ConfigurationSection root,
            PluginSettings settings,
            List<String> warnings
    ) {
        ConfigurationSection section = root.getConfigurationSection("bossbars");
        if (section == null) {
            warnings.add("configs/bossbars.yml: 'bossbars' section is missing. No boss bars are loaded.");
            return List.of();
        }

        LinkedHashMap<String, BossBarDefinition> result = new LinkedHashMap<>();
        for (String id : section.getKeys(false)) {
            String path = "bossbars." + id;
            if (!section.isConfigurationSection(id)) {
                warnings.add(path + " must be a section. Boss bar skipped.");
                continue;
            }
            ConfigurationSection entry = section.getConfigurationSection(id);

            BossBar.Color color = enumValue(
                    BossBar.Color.class,
                    stringValue(entry, "color", "YELLOW", path + ".color", warnings),
                    BossBar.Color.YELLOW,
                    path + ".color",
                    warnings
            );
            BossBar.Overlay overlay = enumValue(
                    BossBar.Overlay.class,
                    stringValue(entry, "overlay", "PROGRESS", path + ".overlay", warnings),
                    BossBar.Overlay.PROGRESS,
                    path + ".overlay",
                    warnings
            );
            double progress = doubleValue(entry, "progress", 0.0, 0.0, 1.0, path + ".progress", warnings);

            List<Condition> conditions = parseConditions(
                    entry.get("conditions"),
                    path + ".conditions",
                    settings.bossBarConditionRefreshTicks(),
                    warnings
            );
            if (conditions == null) {
                warnings.add(path + ": invalid conditions. Boss bar skipped.");
                continue;
            }

            List<TextEntry> texts = parseTexts(entry, path, settings.bossBarConditionRefreshTicks(), warnings);
            if (texts.isEmpty()) {
                warnings.add(path + ": no valid text entries. Boss bar skipped.");
                continue;
            }

            result.put(id, new BossBarDefinition(id, color, overlay, (float) progress, conditions, texts));
        }
        return List.copyOf(result.values());
    }

    private List<ActionBarDefinition> parseActionBars(
            ConfigurationSection root,
            PluginSettings settings,
            List<String> warnings
    ) {
        ConfigurationSection section = root.getConfigurationSection("actionbars");
        if (section == null) {
            warnings.add("configs/actionbars.yml: 'actionbars' section is missing. No action bars are loaded.");
            return List.of();
        }

        LinkedHashMap<String, ActionBarDefinition> result = new LinkedHashMap<>();
        for (String id : section.getKeys(false)) {
            String path = "actionbars." + id;
            if (!section.isConfigurationSection(id)) {
                warnings.add(path + " must be a section. Action bar skipped.");
                continue;
            }
            ConfigurationSection entry = section.getConfigurationSection(id);

            List<Condition> conditions = parseConditions(
                    entry.get("conditions"),
                    path + ".conditions",
                    settings.actionBarConditionRefreshTicks(),
                    warnings
            );
            if (conditions == null) {
                warnings.add(path + ": invalid conditions. Action bar skipped.");
                continue;
            }

            List<TextEntry> texts = parseTexts(entry, path, settings.actionBarConditionRefreshTicks(), warnings);
            if (texts.isEmpty()) {
                warnings.add(path + ": no valid text entries. Action bar skipped.");
                continue;
            }

            result.put(id, new ActionBarDefinition(id, conditions, texts));
        }
        return List.copyOf(result.values());
    }

    private List<TextEntry> parseTexts(
            ConfigurationSection entry,
            String path,
            int defaultConditionRefreshTicks,
            List<String> warnings
    ) {
        List<TextEntry> result = new ArrayList<>();

        if (entry.contains("texts")) {
            if (entry.isString("text")) {
                warnings.add(path + ": both 'text' and 'texts' are set. 'texts' is used.");
            }
            if (!entry.isList("texts")) {
                warnings.add(path + ".texts must be a list of text entries. No text is loaded.");
                return List.of();
            }
            List<?> list = entry.getList("texts");
            if (list == null || list.isEmpty()) {
                warnings.add(path + ".texts is empty. No text is loaded.");
                return List.of();
            }
            for (int i = 0; i < list.size(); i++) {
                String entryPath = path + ".texts[" + i + "]";
                TextEntry textEntry = parseTextEntry(list.get(i), entryPath, defaultConditionRefreshTicks, warnings);
                if (textEntry != null) {
                    result.add(textEntry);
                }
            }
            return List.copyOf(result);
        }

        if (entry.contains("text")) {
            if (!entry.isString("text")) {
                warnings.add(path + ".text must be a string. No text is loaded.");
                return List.of();
            }
            String text = entry.getString("text", "");
            if (text.isEmpty()) {
                warnings.add(path + ".text is empty. No text is loaded.");
                return List.of();
            }
            result.add(new TextEntry(-1, text, List.of()));
            return List.copyOf(result);
        }

        warnings.add(path + ": set 'text' or 'texts'. No text is loaded.");
        return List.of();
    }

    private TextEntry parseTextEntry(
            Object rawEntry,
            String path,
            int defaultConditionRefreshTicks,
            List<String> warnings
    ) {
        Map<String, Object> map = asStringMap(rawEntry);
        if (map == null) {
            warnings.add(path + " must be a map with 'text' and an optional 'duration'. Text entry skipped.");
            return null;
        }

        Object rawText = map.get("text");
        if (!(rawText instanceof String text) || text.isEmpty()) {
            warnings.add(path + ".text must be a non-empty string. Text entry skipped.");
            return null;
        }

        int duration = -1;
        if (map.containsKey("duration")) {
            Integer parsed = asInteger(map.get("duration"));
            if (parsed == null || !(parsed == -1 || parsed >= 1)) {
                warnings.add(path + ".duration must be -1 or a positive number of ticks. Text entry skipped.");
                return null;
            }
            duration = parsed;
        }

        List<Condition> conditions = parseConditions(
                map.get("conditions"),
                path + ".conditions",
                defaultConditionRefreshTicks,
                warnings
        );
        if (conditions == null) {
            warnings.add(path + ": invalid conditions. Text entry skipped.");
            return null;
        }

        String background = null;
        Object rawBg = map.get("background");
        if (rawBg != null) {
            if (!(rawBg instanceof String bg) || bg.isBlank()) {
                warnings.add(path + ".background must be a non-empty string. Ignored.");
            } else {
                background = bg.trim();
            }
        }

        return new TextEntry(duration, text, background, conditions);
    }

    /**
     * @return the parsed conditions (empty when there are none), or null when an entry is invalid
     */
    private List<Condition> parseConditions(
            Object raw,
            String path,
            int defaultRefreshTicks,
            List<String> warnings
    ) {
        if (raw == null) {
            return List.of();
        }
        if (!(raw instanceof List<?> list)) {
            warnings.add(path + " must be a list of conditions (each item starts with '- type:'). Conditions skipped.");
            return null;
        }
        if (list.isEmpty()) {
            return List.of();
        }

        List<Condition> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String entryPath = path + "[" + i + "]";
            Map<String, Object> map = asStringMap(list.get(i));
            if (map == null) {
                warnings.add(entryPath + " must be a map with 'type' and 'value'. Condition skipped.");
                return null;
            }
            Condition condition = parseCondition(map, entryPath, defaultRefreshTicks, warnings);
            if (condition == null) {
                return null;
            }
            result.add(condition);
        }
        return List.copyOf(result);
    }

    private Condition parseCondition(
            Map<String, Object> map,
            String path,
            int defaultRefreshTicks,
            List<String> warnings
    ) {
        Object rawType = map.get("type");
        if (!(rawType instanceof String typeText) || typeText.isBlank()) {
            warnings.add(path + ".type is missing. Condition skipped.");
            return null;
        }
        String type = typeText.trim().toLowerCase(Locale.ROOT);

        int refreshTicks = defaultRefreshTicks;
        if (map.containsKey("refresh-interval")) {
            Integer parsed = asInteger(map.get("refresh-interval"));
            if (parsed == null || parsed < 1) {
                warnings.add(path + ".refresh-interval must be a positive number of ticks. Condition skipped.");
                return null;
            }
            refreshTicks = parsed;
        }

        boolean negate = false;
        if (map.containsKey("negate")) {
            Boolean parsed = asBoolean(map.get("negate"));
            if (parsed == null) {
                warnings.add(path + ".negate must be true or false. Condition skipped.");
                return null;
            }
            negate = parsed;
        }

        return switch (type) {
            case "permission" -> {
                List<String> permissions = parseStringList(map.get("value"), path + ".value", warnings);
                if (permissions == null) {
                    yield null;
                }
                yield Condition.permission(permissions, negate, refreshTicks);
            }
            case "world" -> {
                List<String> worlds = parseStringList(map.get("value"), path + ".value", warnings);
                if (worlds == null) {
                    yield null;
                }
                yield Condition.world(worlds, negate, refreshTicks);
            }
            case "gamemode" -> {
                List<String> names = parseStringList(map.get("value"), path + ".value", warnings);
                if (names == null) {
                    yield null;
                }
                List<GameMode> modes = new ArrayList<>();
                for (String name : names) {
                    try {
                        modes.add(GameMode.valueOf(name.toUpperCase(Locale.ROOT)));
                    } catch (IllegalArgumentException e) {
                        warnings.add(path + ".value has unknown game mode '" + name
                                + "'. Use SURVIVAL, CREATIVE, ADVENTURE, or SPECTATOR. Condition skipped.");
                        yield null;
                    }
                }
                yield Condition.gameMode(modes, negate, refreshTicks);
            }
            case "placeholder" -> {
                Object rawPlaceholder = map.get("placeholder");
                if (!(rawPlaceholder instanceof String placeholder) || placeholder.isBlank()
                        || !placeholder.contains("%")) {
                    warnings.add(path + ".placeholder must be a placeholder such as '%player_level%'. Condition skipped.");
                    yield null;
                }
                Object rawExpected = map.get("value");
                if (rawExpected == null || rawExpected instanceof Map<?, ?> || rawExpected instanceof List<?>) {
                    warnings.add(path + ".value must be a text, number, or true/false value. Condition skipped.");
                    yield null;
                }
                String operatorName = "equals";
                if (map.containsKey("operator")) {
                    if (!(map.get("operator") instanceof String text)) {
                        warnings.add(path + ".operator must be an operator name. Condition skipped.");
                        yield null;
                    }
                    operatorName = text;
                }
                PlaceholderOperator operator = PlaceholderOperator.fromConfig(operatorName);
                if (operator == null) {
                    warnings.add(path + ".operator has unknown value '" + operatorName + "'. Condition skipped.");
                    yield null;
                }
                yield Condition.placeholder(
                        placeholder.trim(),
                        operator,
                        String.valueOf(rawExpected).trim(),
                        negate,
                        refreshTicks
                );
            }
            default -> {
                warnings.add(path + ".type has unknown value '" + type
                        + "'. Use permission, placeholder, world, or gamemode. Condition skipped.");
                yield null;
            }
        };
    }

    /**
     * Reads a string or a list of strings. Returns null after adding a warning when the value is invalid.
     */
    private List<String> parseStringList(Object raw, String path, List<String> warnings) {
        if (raw == null) {
            warnings.add(path + " is missing. Condition skipped.");
            return null;
        }
        if (raw instanceof String || raw instanceof Number || raw instanceof Boolean) {
            String value = String.valueOf(raw).trim();
            if (value.isEmpty()) {
                warnings.add(path + " must not be empty. Condition skipped.");
                return null;
            }
            return List.of(value);
        }
        if (!(raw instanceof List<?> list)) {
            warnings.add(path + " must be a string or a list of strings. Condition skipped.");
            return null;
        }
        if (list.isEmpty()) {
            warnings.add(path + " must not be an empty list. Condition skipped.");
            return null;
        }
        List<String> result = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof String || item instanceof Number || item instanceof Boolean)) {
                warnings.add(path + " must contain only strings. Condition skipped.");
                return null;
            }
            String value = String.valueOf(item).trim();
            if (value.isEmpty()) {
                warnings.add(path + " must not contain empty values. Condition skipped.");
                return null;
            }
            result.add(value);
        }
        return List.copyOf(result);
    }

    private static Map<String, Object> asStringMap(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return null;
        }
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null) {
                return null;
            }
            result.put(entry.getKey().toString(), entry.getValue());
        }
        return result;
    }

    private static ConfigurationSection section(
            ConfigurationSection parent,
            String key,
            String path,
            List<String> warnings
    ) {
        if (parent == null || !parent.contains(key)) {
            return null;
        }
        if (!parent.isConfigurationSection(key)) {
            warnings.add(path + " must be a section. Default values are used.");
            return null;
        }
        return parent.getConfigurationSection(key);
    }

    private static String stringValue(
            ConfigurationSection section,
            String key,
            String defaultValue,
            String path,
            List<String> warnings
    ) {
        if (section == null || !section.contains(key)) {
            return defaultValue;
        }
        Object raw = section.get(key);
        if (raw instanceof String text) {
            return text;
        }
        if (raw instanceof Number || raw instanceof Boolean) {
            return String.valueOf(raw);
        }
        warnings.add(path + " must be a string. Using the default value.");
        return defaultValue;
    }

    private static boolean booleanValue(
            ConfigurationSection section,
            String key,
            boolean defaultValue,
            String path,
            List<String> warnings
    ) {
        if (section == null || !section.contains(key)) {
            return defaultValue;
        }
        Boolean parsed = asBoolean(section.get(key));
        if (parsed == null) {
            warnings.add(path + " must be true or false. Using " + defaultValue + ".");
            return defaultValue;
        }
        return parsed;
    }

    private static Boolean asBoolean(Object raw) {
        if (raw instanceof Boolean value) {
            return value;
        }
        if (raw instanceof String text) {
            if (text.equalsIgnoreCase("true")) {
                return true;
            }
            if (text.equalsIgnoreCase("false")) {
                return false;
            }
        }
        return null;
    }

    private static int intValue(
            ConfigurationSection section,
            String key,
            int defaultValue,
            int minimum,
            String path,
            List<String> warnings
    ) {
        if (section == null || !section.contains(key)) {
            return defaultValue;
        }
        Integer parsed = asInteger(section.get(key));
        if (parsed == null || parsed < minimum) {
            warnings.add(path + " must be an integer >= " + minimum + ". Using " + defaultValue + ".");
            return defaultValue;
        }
        return parsed;
    }

    private static Integer asInteger(Object raw) {
        if (raw instanceof Number number) {
            double value = number.doubleValue();
            int intValue = number.intValue();
            if (value == intValue) {
                return intValue;
            }
            return null;
        }
        if (raw instanceof String text) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static double doubleValue(
            ConfigurationSection section,
            String key,
            double defaultValue,
            double minimum,
            double maximum,
            String path,
            List<String> warnings
    ) {
        if (section == null || !section.contains(key)) {
            return defaultValue;
        }
        Object raw = section.get(key);
        double parsed;
        if (raw instanceof Number number) {
            parsed = number.doubleValue();
        } else if (raw instanceof String text) {
            try {
                parsed = Double.parseDouble(text.trim());
            } catch (NumberFormatException e) {
                warnings.add(path + " must be a number between " + minimum + " and " + maximum
                        + ". Using " + defaultValue + ".");
                return defaultValue;
            }
        } else {
            warnings.add(path + " must be a number between " + minimum + " and " + maximum
                    + ". Using " + defaultValue + ".");
            return defaultValue;
        }
        if (Double.isNaN(parsed) || parsed < minimum || parsed > maximum) {
            double clamped = Double.isNaN(parsed) ? defaultValue : Math.max(minimum, Math.min(maximum, parsed));
            warnings.add(path + " must be between " + minimum + " and " + maximum + ". Using " + clamped + ".");
            return clamped;
        }
        return parsed;
    }

    private static <E extends Enum<E>> E enumValue(
            Class<E> type,
            String raw,
            E defaultValue,
            String path,
            List<String> warnings
    ) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            warnings.add(path + " has unknown value '" + raw + "'. Using " + defaultValue.name() + ".");
            return defaultValue;
        }
    }
}

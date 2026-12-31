package dev.sono.brylndnotify.background;

import dev.sono.brylndnotify.BrylndNotifyPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class BackgroundManager {

    private final BrylndNotifyPlugin plugin;
    private final Map<String, Background> backgrounds = new HashMap<>();

    public BackgroundManager(BrylndNotifyPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        dev.sono.brylndnotify.background.ConfiguredCharacter.reset('\uD001');
        backgrounds.clear();
        File folder = new File(plugin.getDataFolder(), "contents" + File.separator + "backgrounds");
        if (!folder.exists() || folder.listFiles() == null || folder.listFiles().length == 0) {
            folder.mkdirs();
            saveDefaults(folder);
        }
        loadConfigs(folder);
    }

    private void saveDefaults(File folder) {
        String[] imgs = new String[]{"b0", "b1", "b2", "b4", "b8", "b16", "b32", "b64", "b128"};
        for (String bg : imgs) {
            plugin.saveResource("contents/backgrounds/" + bg + ".png", false);
        }
        plugin.saveResource("contents/backgrounds/bedrock_1.yml", false);
        plugin.saveResource("contents/backgrounds/bedrock_2.yml", false);
    }

    private void loadConfigs(File folder) {
        File[] files = folder.listFiles((d, n) -> n.toLowerCase().endsWith(".yml"));
        if (files == null) return;
        for (File configFile : files) {
            try {
                YamlConfiguration config = new YamlConfiguration();
                try (Reader reader = Files.newBufferedReader(configFile.toPath(), StandardCharsets.UTF_8)) {
                    config.load(reader);
                }
                String id = configFile.getName().substring(0, configFile.getName().lastIndexOf('.'));
                int height = config.getInt("middle.height", 14);
                int ascent = config.getInt("middle.ascent", 8);
                File same = configFile.getParentFile();
                ConfiguredCharacter left = ConfiguredCharacter.create(
                        new File(same, config.getString("left.image", "b0") + ".png"),
                        config.getInt("left.ascent", 8),
                        config.getInt("left.height", 14));
                ConfiguredCharacter right = ConfiguredCharacter.create(
                        new File(same, config.getString("right.image", "b0") + ".png"),
                        config.getInt("right.ascent", 8),
                        config.getInt("right.height", 14));
                Background bg = new BackgroundImpl(
                        id, left,
                        ConfiguredCharacter.create(new File(same, config.getString("middle.1", "b1") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.2", "b2") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.4", "b4") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.8", "b8") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.16", "b16") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.32", "b32") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.64", "b64") + ".png"), ascent, height),
                        ConfiguredCharacter.create(new File(same, config.getString("middle.128", "b128") + ".png"), ascent, height),
                        right);
                backgrounds.put(id, bg);
            } catch (Exception e) {
                plugin.getLogger().warning("Could not load background " + configFile.getName() + ": " + e.getMessage());
            }
        }
    }

    public Background backgroundById(String id) {
        return backgrounds.get(id);
    }

    public List<String> ids() {
        return new ArrayList<>(backgrounds.keySet());
    }
}
package dev.sono.brylndnotify;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import dev.sono.brylndnotify.actionbar.ActionBarService;
import dev.sono.brylndnotify.api.BrylndNotifyApi;
import dev.sono.brylndnotify.bossbar.BossBarService;
import dev.sono.brylndnotify.command.NotifyCommand;
import dev.sono.brylndnotify.config.ConfigException;
import dev.sono.brylndnotify.config.ConfigLoader;
import dev.sono.brylndnotify.config.LoadedConfig;
import dev.sono.brylndnotify.config.PluginSettings;
import dev.sono.brylndnotify.integration.BrylndNotifyApiImpl;
import dev.sono.brylndnotify.listener.PlayerConnectionListener;
import dev.sono.brylndnotify.text.TextRenderer;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

/**
 * Paper entry point for brylnd-notify.
 */
public final class BrylndNotifyPlugin extends JavaPlugin {

    private static final List<String> EXTRA_DEFAULT_FILES = List.of(
            "configs/bossbars.yml",
            "configs/actionbars.yml"
    );

    private PluginSettings settings;
    private LoadedConfig config;
    private TextRenderer textRenderer;
    private dev.sono.brylndnotify.background.BackgroundManager backgroundManager;
    private dev.sono.brylndnotify.resourcepack.ResourcePackManager resourcePackManager;
    private BossBarService bossBarService;
    private ActionBarService actionBarService;
    private BukkitTask tickerTask;
    private long currentTick;

    @Override
    public void onEnable() {
        saveDefaultFiles();

        this.textRenderer = new TextRenderer(this);
        this.backgroundManager = new dev.sono.brylndnotify.background.BackgroundManager(this);
        this.resourcePackManager = new dev.sono.brylndnotify.resourcepack.ResourcePackManager(this, backgroundManager);
        this.bossBarService = new BossBarService(this, textRenderer);
        this.actionBarService = new ActionBarService(this, textRenderer);

        try {
            this.config = new ConfigLoader(this).load();
        } catch (ConfigException e) {
            getSLF4JLogger().error("Could not load configuration: {}", e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        applyConfig();

        getServer().getServicesManager().register(
                BrylndNotifyApi.class,
                new BrylndNotifyApiImpl(bossBarService, actionBarService),
                this,
                ServicePriority.Normal
        );

        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(this), this);
        registerCommands();

        getSLF4JLogger().info(
                "Enabled with {} boss bar(s) and {} action bar(s).",
                config.bossBars().size(),
                config.actionBars().size()
        );
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        if (bossBarService != null) {
            bossBarService.shutdown();
        }
        if (actionBarService != null) {
            actionBarService.shutdown();
        }
    }

    /**
     * Reloads all config files. If a file cannot be read, the old configuration stays active.
     */
    public ReloadResult reloadPlugin() throws ConfigException {
        long start = System.nanoTime();
        LoadedConfig next = new ConfigLoader(this).load();
        this.config = next;
        applyConfig();
        long millis = (System.nanoTime() - start) / 1_000_000L;
        return new ReloadResult(next.bossBars().size(), next.actionBars().size(), millis);
    }

    private void applyConfig() {
        this.settings = config.settings();
        this.textRenderer.updateSettings(settings);
        this.backgroundManager.load();
        if (!settings.resourcePackDisableGenerationOnStart()) {
            this.resourcePackManager.generate();
        }
        this.bossBarService.reload(config.bossBars());
        this.actionBarService.reload(config.actionBars());

        for (String warning : config.warnings()) {
            getSLF4JLogger().warn("Config: {}", warning);
        }

        startTicker();
    }

    private void saveDefaultFiles() {
        saveDefaultConfig();
        try {
            Files.createDirectories(getDataFolder().toPath().resolve("configs"));
        } catch (IOException e) {
            getSLF4JLogger().error("Could not create the configs folder: {}", e.getMessage());
        }
        for (String path : EXTRA_DEFAULT_FILES) {
            if (Files.notExists(getDataFolder().toPath().resolve(path))) {
                saveResource(path, false);
            }
        }
    }

    private void startTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        tickerTask = getServer().getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
    }

    private void tick() {
        currentTick++;
        // The services ignore config entries that are disabled. API overrides
        // still need ticks even when both config modules are off.
        bossBarService.tick();
        actionBarService.tick();
    }

    private void registerCommands() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();
            commands.register(
                    "notify",
                    "Reload boss bars and action bars",
                    List.of(),
                    new NotifyCommand(this)
            );
        });
    }

    public void handleQuit(UUID playerId) {
        bossBarService.removePlayer(playerId);
        actionBarService.removePlayer(playerId);
        if (config != null) {
            config.clearCachedCondition(playerId);
        }
    }

    public void sendMessage(CommandSender sender, String message, TagResolver resolver) {
        Component prefix = textRenderer.renderStatic(settings.messages().prefix(), TagResolver.empty());
        Component body = textRenderer.renderStatic(message, resolver);
        sender.sendMessage(prefix.append(body));
    }

    public void debug(String message) {
        if (settings != null && settings.debug()) {
            getSLF4JLogger().info("[DEBUG] {}", message);
        }
    }

    public PluginSettings settings() {
        return settings;
    }

    public TextRenderer textRenderer() {
        return textRenderer;
    }

    public dev.sono.brylndnotify.background.BackgroundManager backgroundManager() {
        return backgroundManager;
    }

    public dev.sono.brylndnotify.resourcepack.ResourcePackManager resourcePackManager() {
        return resourcePackManager;
    }

    public long currentTick() {
        return currentTick;
    }

    /**
     * Result of a successful reload.
     */
    public record ReloadResult(int bossBars, int actionBars, long millis) {
    }
}

package dev.sono.brylndnotify.config;

/**
 * Values from config.yml. All tick values are positive unless stated otherwise.
 */
public record PluginSettings(
        int configVersion,
        boolean debug,
        boolean bossBarsEnabled,
        boolean actionBarsEnabled,
        int bossBarConditionRefreshTicks,
        int bossBarTextRefreshTicks,
        int actionBarConditionRefreshTicks,
        int actionBarTextRefreshTicks,
        int actionBarResendTicks,
        boolean legacyColorCodes,
        Messages messages,
        boolean resourcePackDisableGenerationOnStart,
        String resourcePackNamespace,
        String resourcePackFont,
        String resourcePackTransparentBossBarColor
) {

    public static final int CURRENT_CONFIG_VERSION = 1;

    public static final Messages DEFAULT_MESSAGES = new Messages(
            "<gradient:#ffcc00:#ff8800><bold>brylnd-notify</bold></gradient> <dark_gray>»</dark_gray> ",
            "<green>Reloaded <white><bossbars></white> boss bar(s) and <white><actionbars></white> action bar(s) in <white><time> ms</white>.</green>",
            "<red>Reload failed. Check the console for details.</red>",
            "<red>You do not have permission to use this command.</red>",
            "<gray>Usage: <white>/notify reload</white> or <white>/notify test <bossbar|actionbar|reset> [player]</white></gray>"
    );

    public record Messages(
            String prefix,
            String reloaded,
            String reloadFailed,
            String noPermission,
            String usage
    ) {
    }
}

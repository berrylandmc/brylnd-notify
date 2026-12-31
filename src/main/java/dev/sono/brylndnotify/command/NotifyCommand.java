package dev.sono.brylndnotify.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import dev.sono.brylndnotify.BrylndNotifyPlugin;
import dev.sono.brylndnotify.api.BrylndNotifyApi;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Handles /notify reload and /notify test. The command is registered through the Paper
 * lifecycle command API.
 */
public final class NotifyCommand implements BasicCommand {

    public static final String PERMISSION = "brylndnotify.command.reload";
    public static final String TEST_PERMISSION = "brylndnotify.command.test";

    private static final List<String> TEST_MODES = List.of("bossbar", "actionbar", "reset");

    private final BrylndNotifyPlugin plugin;

    public NotifyCommand(BrylndNotifyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length == 0) {
            sendUsage(sender);
            return;
        }

        String sub = args[0].toLowerCase();
        if (sub.equals("reload")) {
            if (!sender.hasPermission(PERMISSION)) {
                sendNoPermission(sender);
                return;
            }
            if (args.length != 1) {
                sendUsage(sender);
                return;
            }
            reload(sender);
            return;
        }

        if (sub.equals("test")) {
            if (!sender.hasPermission(TEST_PERMISSION)) {
                sendNoPermission(sender);
                return;
            }
            test(sender, args);
            return;
        }

        sendUsage(sender);
    }

    private void reload(CommandSender sender) {
        try {
            BrylndNotifyPlugin.ReloadResult result = plugin.reloadPlugin();
            TagResolver placeholders = TagResolver.resolver(
                    Placeholder.unparsed("bossbars", Integer.toString(result.bossBars())),
                    Placeholder.unparsed("actionbars", Integer.toString(result.actionBars())),
                    Placeholder.unparsed("time", Long.toString(result.millis()))
            );
            plugin.sendMessage(sender, plugin.settings().messages().reloaded(), placeholders);
            plugin.getSLF4JLogger().info(
                    "Reloaded {} boss bar(s) and {} action bar(s) in {} ms (by {}).",
                    result.bossBars(),
                    result.actionBars(),
                    result.millis(),
                    sender.getName()
            );
        } catch (Exception e) {
            plugin.getSLF4JLogger().error("Failed to reload configuration: {}", e.getMessage(), e);
            plugin.sendMessage(sender, plugin.settings().messages().reloadFailed(), TagResolver.empty());
        }
    }

    private void test(CommandSender sender, String[] args) {
        if (args.length < 2 || args.length > 3) {
            sendUsage(sender);
            return;
        }

        String mode = args[1].toLowerCase();
        if (!TEST_MODES.contains(mode)) {
            sendUsage(sender);
            return;
        }

        Player target;
        if (args.length == 3) {
            target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                sendTestMessage(sender, "<red>Player <white><player></white> is not online.</red>", args[2]);
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sendTestMessage(sender, "<red>Use <white>/notify test <mode> <player></white> from the console.</red>", "");
            return;
        }

        BrylndNotifyApi api = BrylndNotifyApi.get();
        switch (mode) {
            case "bossbar" -> {
                Component text = MiniMessage.miniMessage().deserialize(
                        "<gradient:#ffcc00:#ff8800><bold>Test Boss Bar</bold></gradient> <white>»</white> <green>It works!</green>"
                );
                api.showBossBar(target, text, 1.0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
                sendTestMessage(sender, "<green>Sent a test boss bar to <white><player></white>.</green>", target.getName());
            }
            case "actionbar" -> {
                Component text = MiniMessage.miniMessage().deserialize(
                        "<yellow>Test Action Bar</yellow> <white>»</white> <green>It works!</green>"
                );
                api.showActionBar(target, text);
                sendTestMessage(sender, "<green>Sent a test action bar to <white><player></white>.</green>", target.getName());
            }
            case "reset" -> {
                api.reset(target);
                sendTestMessage(sender, "<green>Cleared test displays and resumed config displays for <white><player></white>.</green>", target.getName());
            }
            default -> sendUsage(sender);
        }
    }

    private void sendUsage(CommandSender sender) {
        plugin.sendMessage(sender, plugin.settings().messages().usage(), TagResolver.empty());
    }

    private void sendNoPermission(CommandSender sender) {
        plugin.sendMessage(sender, plugin.settings().messages().noPermission(), TagResolver.empty());
    }

    private void sendTestMessage(CommandSender sender, String message, String playerName) {
        plugin.sendMessage(sender, message, Placeholder.unparsed("player", playerName));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length <= 1) {
            List<String> options = new ArrayList<>();
            if (sender.hasPermission(PERMISSION)) {
                options.add("reload");
            }
            if (sender.hasPermission(TEST_PERMISSION)) {
                options.add("test");
            }
            return options;
        }

        if (!sender.hasPermission(TEST_PERMISSION) || !args[0].equalsIgnoreCase("test")) {
            return List.of();
        }

        if (args.length == 2) {
            return TEST_MODES;
        }
        if (args.length == 3) {
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return names;
        }
        return List.of();
    }
}

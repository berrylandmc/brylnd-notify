# brylnd-notify

A small Paper plugin for boss bars and action bars.

Author: **Sono**

- Built against the Paper API (`paper-plugin.yml`, Paper lifecycle commands, Adventure).
- Uses Paper's native boss bar and action bar APIs. No packets and no NMS.
- Supports multiple boss bars, rotating texts, conditions, MiniMessage, legacy color codes,
  built-in placeholders, and optional PlaceholderAPI placeholders.
- Has a public API. Other plugins can show their own boss bar or action bar for a player,
  or pause the config displays for that player.
- Validates every config entry and reports problems in the console without breaking the
  server. A failed reload keeps the old configuration.

## Requirements

- Paper 26.4 or newer (built and tested with Paper 26.4.1 build 94)
- Java 25
- PlaceholderAPI (optional)

## Install

1. Run `./gradlew build`.
2. Copy `build/libs/brylnd-notify-1.0.3.jar` into your server's `plugins` folder.
   Do not install `brylnd-notify-api-1.0.3.jar`. It is only for other plugins to compile against.
3. Start the server. The plugin creates:
   - `plugins/brylnd-notify/config.yml`
   - `plugins/brylnd-notify/configs/bossbars.yml`
   - `plugins/brylnd-notify/configs/actionbars.yml`
4. Edit the files and run `/notify reload`.

## Commands and permissions

| Command | Permission | Description |
| --- | --- | --- |
| `/notify reload` | `brylndnotify.command.reload` | Reloads all config files. |
| `/notify test bossbar [player]` | `brylndnotify.command.test` | Shows the test boss bar to you or to a player. |
| `/notify test actionbar [player]` | `brylndnotify.command.test` | Shows the test action bar to you or to a player. |
| `/notify test reset [player]` | `brylndnotify.command.test` | Clears the test displays and resumes the config displays. |

The permissions default to server operators. The commands also work from the console. From
the console, add a player name to every `/notify test` command.

The test commands use the public API. The test boss bar replaces the config boss bars and
the test action bar replaces the config action bar for that player until you run
`/notify test reset <player>`, reload the server, or the player leaves.

## Configuration

The config files have a short guide at the top and commented examples at the bottom.
`config.yml` holds settings and messages. The display files hold boss bars and action bars.

- Values in ticks use 20 ticks = 1 second.
- A missing option uses its default. A wrong value prints a warning and uses the default
  for that option. Invalid display entries are skipped with a warning.
- A failed `/notify reload` keeps the old configuration. Reloading does not remove API
  overrides or pause states.
- `config-version` detects old config files. Do not change it by hand.

### `config.yml`

- `debug`: print extra messages to the console.
- `modules.bossbars` / `modules.actionbars`: turn each display type on or off.
- `bossbars.condition-refresh-ticks`: how often boss bar conditions are checked (1 or more).
- `bossbars.placeholder-refresh-ticks`: how often boss bar text is refreshed (1 or more).
- `actionbars.condition-refresh-ticks`: how often action bar conditions are checked (1 or more).
- `actionbars.placeholder-refresh-ticks`: how often action bar text is refreshed (1 or more).
- `actionbars.resend-ticks`: re-send the action bar after this many ticks (0 or more).
  This brings the bar back when another plugin or a system message replaces it. Set `0`
  to send only when the text changes. API action bars use this setting too.
- `text.legacy-color-codes`: allow `&e` and `&#ffaa00` style colors in texts and messages.
- `messages`: command messages. They use MiniMessage. `prefix` is added in front of every
  message. `reloaded` supports `<bossbars>`, `<actionbars>`, and `<time>`.

### `configs/bossbars.yml`

Every boss bar with matching conditions is shown. File order is screen order. Each boss bar
has `color`, `overlay`, `progress`, optional `conditions`, and either `text` or `texts`.

### `configs/actionbars.yml`

The first action bar with matching conditions is shown. Put the most specific action bars
first. Each action bar has optional `conditions` and either `text` or `texts`.

Both display files use the same text and condition format. The header of `bossbars.yml`
contains the quick reference and examples. `actionbars.yml` contains its own options and
an example.

### Text and placeholders

- Text uses [MiniMessage](https://docs.advntr.dev/minimessage/format): `<yellow>`, `<bold>`,
  `<gradient:#ffcc00:#ff8800>`, and so on.
- Legacy `&` color codes work when `text.legacy-color-codes` is `true`.
- Built-in placeholders: `%player%`, `%displayname%`, `%world%`, `%ping%`, `%health%`,
  `%max_health%`, `%food%`, `%level%`, `%online%`, `%max_players%`, `%tps%`.
- PlaceholderAPI placeholders such as `%vault_eco_balance%` work when PlaceholderAPI is installed.
  Unknown placeholders stay unchanged.

### Conditions

`conditions` is a list. All entries must match.

| Type | Fields | Match rule |
| --- | --- | --- |
| `permission` | `value` (string or list) | The player has every listed permission. |
| `placeholder` | `placeholder`, `operator`, `value` | The resolved placeholder matches `value`. |
| `world` | `value` (string or list) | The player is in one of the listed worlds. |
| `gamemode` | `value` (string or list) | The player is in one of the listed game modes. |

Optional fields: `negate` inverts the result. `refresh-interval` sets how many ticks the result
is cached for that condition.

Placeholder operators: `equals`, `not-equals`, `contains`, `starts-with`, `ends-with`,
`greater-than`, `greater-or-equal`, `less-than`, `less-or-equal`. Numeric operators compare
numbers; a non-number value does not match.

### Text entries

A text entry has `text`, optional `duration` in ticks, and optional `conditions`.
`duration: -1` keeps the text on screen until its conditions fail. With `texts`, the plugin
moves to the next text whose conditions match. If no text matches, the display is hidden and
checked again shortly.

## Developer API

Other plugins can control what brylnd-notify shows to a player through `BrylndNotifyApi`.

The API comes in two forms:

- `build/libs/brylnd-notify-api-1.0.3.jar` has only the API classes. Use this to compile
  against it.
- The main plugin jar also contains the API classes. Do not install the API jar as a plugin.

### Add the dependency

In your plugin's `paper-plugin.yml`, depend on `brylnd-notify` and join its class path:

```yaml
dependencies:
  server:
    brylnd-notify:
      load: BEFORE
      required: true
      join-classpath: true
```

`join-classpath` defaults to `true`, but writing it here makes the requirement clear.
Paper plugins cannot use another plugin's classes without this dependency.

Then add the API jar as a compile-only dependency. The easiest way is JitPack. It
needs no account and no token:

```kotlin
repositories {
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("com.github.berrylandmc.brylnd-notify:brylnd-notify-api:v1.0.3")
}
```

The first build can take a minute while JitPack builds the tag. Use the API only at
compile time. At runtime the classes come from the main plugin jar.

Other options:

- Download `brylnd-notify-api-1.0.3.jar` from the
  [latest release](https://github.com/berrylandmc/brylnd-notify/releases) and use
  `compileOnly(files("libs/brylnd-notify-api-1.0.3.jar"))`.
- Use [GitHub Packages](https://github.com/berrylandmc/brylnd-notify/packages) with
  `compileOnly("dev.sono:brylnd-notify-api:1.0.3")`. GitHub Packages needs a GitHub
  token with `read:packages`, even for public packages:

```kotlin
repositories {
    maven {
        url = uri("https://maven.pkg.github.com/berrylandmc/brylnd-notify")
        credentials {
            username = "your-github-name"
            password = System.getenv("GITHUB_TOKEN")
        }
    }
}
```

### Use the API

```java
import dev.sono.brylndnotify.api.BrylndNotifyApi;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

BrylndNotifyApi api = BrylndNotifyApi.get();

Component title = MiniMessage.miniMessage().deserialize("<red>Boss <white>Angry Slime</white>");
api.showBossBar(player, title, 0.5f, BossBar.Color.RED, BossBar.Overlay.NOTCHED_10);
api.showActionBar(player, Component.text("+10 coins"));

// Hide config displays for this player. API bars stay visible.
api.setPaused(player, true);

// Clear both API bars, cancel the pause, and let the config displays return.
api.reset(player);
```

| Method | Behavior |
| --- | --- |
| `showBossBar(player, text, progress, color, overlay)` | Shows one custom boss bar. It replaces all config boss bars for that player. A second call updates the same bar. |
| `showBossBar(player, text)` | Same as above, with progress `1.0`, color `YELLOW`, and overlay `PROGRESS`. |
| `clearBossBar(player)` | Removes the custom boss bar and gives control back to the config. Returns `true` if a custom bar was active. |
| `showActionBar(player, text)` | Shows a custom action bar. It replaces the config action bar for that player. A second call updates the text. |
| `clearActionBar(player)` | Removes the custom action bar and gives control back to the config. Returns `true` if a custom action bar was active. |
| `setPaused(player, paused)` | Pauses or resumes the config displays for that player. Custom API bars stay visible. New players start unpaused. |
| `isPaused(player)` | Returns `true` if the config displays are paused for that player. |
| `reset(player)` | Clears both custom bars, cancels the pause, and lets the config displays return. |
| `hasBossBarOverride(player)` | Returns `true` if a custom boss bar is active. |
| `hasActionBarOverride(player)` | Returns `true` if a custom action bar is active. |

Good to know:

- Custom displays are overrides. They stay active until you clear them, call `reset`, or the
  player leaves the server. Config displays return on the next tick after an override ends,
  unless the player is paused.
- `text` is an Adventure `Component` and is used as given. The API does not parse MiniMessage
  or placeholders. Parse them in your plugin first if you need them.
- Config and API action bars use `actionbars.resend-ticks` to recover from other action bar
  messages.
- The pause state is shared by all plugins. The last call wins.
- Call these methods from the server thread. Methods that change a player's displays need
  an online player and throw `IllegalArgumentException` for an offline player.
- `progress` must be from `0.0` to `1.0`. A bad value throws `IllegalArgumentException`.
- `BrylndNotifyApi.get()` throws `IllegalStateException` when brylnd-notify is not enabled.

## Notes

- Only boss bars and action bars are included. `%np_*%` placeholders are not supported.
- A resource pack is generated on every reload under `plugins/brylnd-notify/ResourcePack` and
  `plugins/brylnd-notify/resourcepack.zip`. It makes one boss bar color transparent and adds
  background images for boss bar and action bar text. Host or merge the zip with your pack
  plugin. Add `background: <name>` to a text entry to draw that background behind its text.
- Boss bars and action bars use Paper's native APIs instead of packets. Other plugins' action
  bar messages cannot be intercepted without packets, so `actionbars.resend-ticks` controls
  how quickly the custom action bar returns after an external message.
- Old config files are not migrated.
- The public API lets other plugins replace or pause the displays per player.

## Build and local test

```bash
./gradlew build
./gradlew run-paper
```

`build` creates two jars:

- `build/libs/brylnd-notify-1.0.3.jar`: the plugin.
- `build/libs/brylnd-notify-api-1.0.3.jar`: the API classes for other plugins.

`run-paper` starts a local Paper 26.4.1 server under `run/`. Accept the Minecraft EULA in
`run/eula.txt` if the server asks for it.

## Release

A push of a tag like `v1.0.3`, or publishing a GitHub release for that tag, runs
`.github/workflows/release.yml`. The workflow builds both jars, publishes `dev.sono:brylnd-notify:1.0.3` and `dev.sono:brylnd-notify-api:1.0.3` to
GitHub Packages, and creates or updates the GitHub release with both jars attached.
The version in the tag must match `project_version`.
The workflow can also be started by hand from the Actions tab.

JitPack builds the API jar from each tag when someone first requests it. No extra
release step is needed for JitPack. `jitpack.yml` selects Java 25 for that build.

## License

GNU General Public License v3.0. See [LICENSE](LICENSE).

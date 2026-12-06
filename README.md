# FasterMinecarts

Faster minecarts for Paper, Spigot and Purpur that stay on the track.

Vanilla minecarts crawl along at 8 blocks per second, and the moment you push them harder they start to misbehave: they hop off slopes, fly across the top of hills and spin out on corners. FasterMinecarts raises the speed limits and then does the unglamorous work of keeping fast carts glued to the rails.

Everything is configurable, from speed limits and slope handling to block modifiers, effects and every message the plugin sends. You can edit the config by hand or change it live from the in-game command.

## Features

- **Separate speed limits per cart type.** Empty carts, carts with a player, carts with a mob, chest, hopper, furnace, TNT, spawner and command block minecarts each get their own limit.
- **Slope handling.** Fast carts are kept on ascending and descending rails by aligning their velocity with the rail, pulling them back onto a rail that is just above or below them, and adding a small downhill attraction so they hug the track on the way down.
- **Curve and slope braking.** The plugin looks ahead along the track and brakes smoothly before sharp curves and slopes, so a cart arrives at a corner at a speed it can actually take.
- **Rail base blocks.** Put a gold block under a rail to speed carts up, soul sand to slow them down. Add or remove blocks from the config or with `/fmc block`.
- **Passenger only mode.** Optionally leave everything that is not carrying a passenger on vanilla behaviour.
- **Effects.** Sounds and particles for boost blocks, braking and a speed trail. All optional.
- **Live editing.** `/fmc set` changes any setting and saves it straight to `config.yml`. `/fmc reload` picks up manual edits without a restart.
- **Custom messages.** Every message supports MiniMessage on Paper and Purpur, legacy `&` colours and `&#rrggbb` hex colours everywhere.

## Compatibility

- Paper, Purpur and Spigot, built against the 1.20.4 API and running on newer versions. Java 17 or newer.
- Folia is not supported.
- Vanilla caps minecart velocity at 2 blocks per tick. That means an empty cart tops out at 40 blocks per second and a ridden cart at 30, because ridden carts only move 75% of their velocity each tick. The defaults respect that.
- Servers that enable the experimental minecart behaviour introduced in newer Minecraft versions use different cart physics. The plugin is written for the classic behaviour, so test it on your server version before relying on it.

## Installation

1. Download the jar from the Modrinth page or the GitHub releases.
2. Drop it into your `plugins` folder.
3. Start the server. A `config.yml` is created in `plugins/FasterMinecarts`.

## Commands

The main command is `/fasterminecarts`, or `/fmc` for short.

| Command | Description |
| --- | --- |
| `/fmc help` | Lists the available commands. |
| `/fmc info` | Shows the settings that are currently active. |
| `/fmc reload` | Reloads `config.yml` without a restart. |
| `/fmc set <path> <value>` | Changes any setting and saves it. Tab completion lists every path and suggests the current value. |
| `/fmc block add <material> <multiplier>` | Adds or updates a rail base block. |
| `/fmc block remove <material>` | Removes a rail base block. |
| `/fmc block list` | Lists the configured rail base blocks. |

A few examples:

```
/fmc set speed.max-blocks-per-second.player 30
/fmc set curves.max-blocks-per-second 12
/fmc set general.passenger-only true
/fmc set general.enabled-worlds world,world_nether
/fmc block add emerald_block 2.0
/fmc block remove soul_sand
```

Use `all` as the value of a list setting to reset it to empty, which means every world for `general.enabled-worlds`.

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `fasterminecarts.admin` | op | Allows every `/fmc` subcommand. |

The plugin has no player-facing permissions. Speed changes apply to every minecart in the enabled worlds.

## Configuration

The default `config.yml` is commented, so most of it explains itself. The parts worth knowing about:

**Speeds.** Everything is in blocks per second. `speed.max-blocks-per-second` holds one limit per cart type and `speed.absolute-max-blocks-per-second` is a ceiling nothing can exceed. Carts only accelerate with powered rails or boost blocks, exactly like vanilla, so the limits are caps rather than a guaranteed speed.

**Slopes and curves.** `slopes` and `curves` each have a speed cap. With `lookahead` enabled the plugin scans up to `lookahead.max-blocks` rails ahead and brakes before a cart reaches them, using the deceleration in `braking`. If carts still lose the track on your layout, lower the slope or curve cap or raise the braking strength.

**Rail hugging.** `physics.rail-hugging` catches a cart that has just left the track on a slope transition and steers it back onto a rail that is directly above it or up to `search-depth` blocks below it. It only works for a few ticks, controlled by `max-airborne-ticks`, so carts that genuinely derail still derail.

**Block modifiers.** Any block placed under a rail can carry a multiplier. A value above `1.0` raises the cart's speed limit and accelerates it while it rolls over the block. A value below `1.0` slows the cart down to that fraction of its normal limit. A cart at high speed only touches a block for a moment, so a stretch of several boost blocks works better than a single one.

```yaml
block-modifiers:
  enabled: true
  materials:
    GOLD_BLOCK: 1.5
    SOUL_SAND: 0.5
```

**Messages.** `messages.format` can be `AUTO`, `MINIMESSAGE` or `LEGACY`. `AUTO` uses MiniMessage where the server has it and falls back to `&` codes on Spigot. Setting a message to an empty string silences it.

## Building from source

You need JDK 17 or newer and Maven.

```
mvn clean package
```

The jar ends up in `target/`. A GitHub Actions workflow builds it on every push and attaches it to published releases.

## Contributing

Issues and pull requests are welcome. The code deliberately has no comments, so please keep names descriptive and methods small enough to read on their own.

## License

Released under the [MIT License](LICENSE).

<img src="assets/icon.png" width="128" alt="">

# TrimmedMobs

[![Build](https://github.com/Axenavi/TrimmedMobs/actions/workflows/build.yml/badge.svg)](https://github.com/Axenavi/TrimmedMobs/actions/workflows/build.yml)

A Paper plugin that lets zombies, skeletons and other mobs spawn with armor trims.

## How it works

When a mob spawns wearing armor, it has a chance to get trims on it. Mobs without armor are not changed, and mobs do not get extra armor. If a mob drops a trimmed piece, players can keep it.

Trims are read from the server, so ones added by updates and data packs work too. Mobs created by commands or other plugins are left alone.

## Requirements

- Paper 1.21.4 or newer (tested on 1.21.4, 26.3 and 26.4.1)
- Java 21 for Paper 1.21, or Java 25 for Paper 26

## Install

1. Download the `TrimmedMobs` jar from the [latest release](https://github.com/Axenavi/TrimmedMobs/releases/latest).
2. Copy it into your server's `plugins` folder.
3. Restart the server.

To build and test it yourself, run `mvn package`. The jar is created in `target`.

## Configuration

Edit `plugins/TrimmedMobs/config.yml`, then run `/trimmedmobs reload`:

| Setting | Default | What it does |
| --- | --- | --- |
| `trim-chance` | `0.3` | Chance that an armored mob gets trims. `0.3` is 30%. |
| `matching-set` | `true` | Gives every piece on a mob the same trim. |
| `include-spawners` | `true` | Whether mobs from spawners and trial spawners can have trims. |
| `excluded-patterns` | none | Patterns that are never used, for example `[silence, ward]`. |
| `excluded-materials` | none | Materials that are never used, for example `[netherite]`. |
| `check-for-updates` | `true` | Looks for a newer version when the server starts. |

## Command

| Command | Permission | Default | What it does |
| --- | --- | --- | --- |
| `/trimmedmobs reload` | `trimmedmobs.reload` | Operators | Applies changes to `config.yml` without a restart. If the file has a mistake, the old settings stay. |

## Update notices

On startup, the plugin looks at this repository's latest release page. If there is a newer version, it says so in the console and to players with `trimmedmobs.update` (operators by default). It never downloads anything.

## Statistics

This plugin uses [bStats](https://bstats.org/plugin/bukkit/TrimmedMobs/36211) to count anonymously how many servers run it. To turn that off for all your plugins, set `enabled` to `false` in `plugins/bStats/config.yml`.

## License

[MIT](LICENSE)

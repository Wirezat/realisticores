# Configuration and commands

Files live in `config/realisticores/` and reload while the game runs. Changes to deposits apply to new chunks. Every value is explained in the files.

| In `main.toml` | What it does |
| --- | --- |
| `enabled` | switches a deposit |
| one switch per ore | off: the deposit still forms, with plain rock instead of the ore |
| `abundance` | how often a deposit forms, 0.01 to 10; laterite only gets rarer |
| `size` | how wide a deposit is, 0.5 to 2; laterite has none |
| `[placer]` | switches placers |
| `suppressedOres`, `exemptMods`, `featureOres`, `oreBlockOverrides` | see [Compatibility](compatibility.md) |

`client.toml` holds `panAnimation`, the moving water in the pan, and `starAnimation`, the living Nether Star in the Phlegethon Forge.

Datapacks can change ore shares and replacement blocks in `data/realisticores/deposits/*.json`.

## Commands

`/locate realisticores <target>` finds the nearest deposit. Tab completion lists the targets.

[Back to the README](../README.md)

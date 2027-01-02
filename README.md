<p align="center"><img src=".github/assets/items.png" alt="Natural diamond, anthracite, lignite, chalcopyrite, malachite, raw limonite, raw hematite, raw magnetite and a pan" width="640"></p>

<h1 align="center">RealisticOres</h1>

<p align="center"><strong>Ores sit in deposits that form the way the real ones do.</strong></p>

<p align="center">
  <a href="https://github.com/Wirezat/realisticores/actions/workflows/build.yml"><img src="https://github.com/Wirezat/realisticores/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat" alt="Minecraft 1.21.1">
  <img src="https://img.shields.io/badge/NeoForge-21.1-E04E14?style=flat" alt="NeoForge 21.1">
  <img src="https://img.shields.io/badge/license-MIT-blue?style=flat" alt="License: MIT">
</p>

RealisticOres replaces scattered ore blobs with **deposits**: bodies of rock with a shape, zones and signs you can read from the surface. Diamonds sit in kimberlite pipes, coal in sedimentary basins, copper in weathered porphyry. Find the deposit and you find the ore.

- **Read the land.** Stained soil, loose ore pieces and bare rock give a deposit away.
- **Pan the rivers.** Deposits shed grains that lead upstream to their source.
- **Work the ore.** Roast it, smelt it in the crucible, the shaft furnace or the phlegethon forge, forge it on the anvil.
- **Cast the metal.** A tundish takes it from the furnace while it is liquid and pours it into molds for nuggets, ingots, blocks and buckets.
- **Set it up your way.** Every deposit and every ore has a switch.

## Deposits

| Deposit | Main finds |
| --- | --- |
| [Kimberlite pipes](guide/kimberlite-pipes.md) | diamond, peridot, graphite, adamantite |
| [Coal basins](guide/coal-basins.md) | coal, lignite, anthracite, uranium, sal ammoniac, morkite, banglum |
| [Porphyry copper](guide/porphyry-copper.md) | copper, gold, molybdenum |
| [Bog iron](guide/bog-iron.md) | early iron, manganese, vivianite, aquarium |
| [Iron formations](guide/iron-formations.md) | iron, manganese, tiger's eye, quadrillum |
| [Granite greisen](guide/granite-greisen.md) | tin, tungsten, molybdenum, arsenic, lithium, zinc, lapis lazuli, topaz, fluorite |
| [Ore veins](guide/ore-veins.md) | redstone, antimony, gold, silver, lead, zinc, truesilver |
| [Laterite](guide/laterite.md) | aluminium, nickel, cobalt, prometheum |
| [Ophiolite massifs](guide/laterite.md#ophiolite-massifs) | chromium, osmium, iridium, orichalcum |
| [Mafic intrusions](guide/mafic-intrusions.md) | platinum, chromium, vanadium, nickel, copper, cobalt, orichalcum |
| [Evaporite basins](guide/evaporite-basins.md) | salt, potash, sulfur, emerald, carmot |
| [Salt pans](guide/evaporite-basins.md#salt-pans) | salt, lithium, saltpeter, carmot |
| [Beach placers](guide/beach-placers.md) | titanium, zirconium, cerium, thorium |
| [Impact craters](guide/impact-craters.md) | meteoric iron, starrite, stellarite, quadrillum, adamantite, unobtainium |
| [Ley lines](guide/ley-lines.md) | runic stone, runite, lunar ore, arcane crystal, verglas |

## Guide

- [Prospecting](guide/prospecting.md): pans, placers, survey maps, field book
- [Metals and crystal press](guide/metals.md): from ore to ingot, casting, synthetic diamonds
- [Configuration and commands](guide/configuration.md)
- [Compatibility](guide/compatibility.md): other mods, tags, molten metals, modpacks

## Building

Requires JDK 21. `./gradlew build` puts the jar in `build/libs`, `./gradlew runClient` starts a dev client. After changing datagen, run `./gradlew runData`.

## Credits

Thanks to [Gneiss Name](https://www.youtube.com/@GneissName) for the inspiration behind this project.

Thanks to [DaFuqs](https://github.com/DaFuqs), creator of [Spectrum](https://github.com/DaFuqs/Spectrum), who heavily influenced the style of this project.

Thanks to [Noaaan](https://github.com/Noaaan), creator of [Mythic Metals](https://github.com/Noaaan/MythicMetals), which the fantasy metals of this project are mostly based on. Their raw materials, ingots, nuggets and blocks use its textures; orichalcum, adamantite and truesilver are recolored.

## AI notice

AI was used as part of the execution process and quality control, but not for the creative work behind this project.
All code was manually reviewed and approved by me.

## License

[MIT](LICENSE)

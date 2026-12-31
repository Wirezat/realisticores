# Compatibility

## Other ores

An enabled ore removes every overworld ore with the same `c:ores/*` tag, from vanilla and from other mods. Large vanilla iron and copper veins lose their ore too. Other dimensions stay as they are.

Four settings in `main.toml` change this:

**`exemptMods`** lists mods that keep their ores. Alex's Caves and Spectrum are on it by default: their ores have mechanics of their own and are part of how you progress through the mod.

**`suppressedOres`** removes more ores, by block id or tag. Use it for an ore without a common tag, or one you do not want in your world: `"othermod:strange_ore"` or `"#c:ores/tin"`.

**`featureOres`** tells RealisticOres which ore a feature places. Most mods name the ore block in the feature's config, and it is found on its own. Some place it from code instead, so the feature keeps generating. You need this setting when another mod's ore still turns up although its tag is suppressed. Enter the id of the configured feature and the ore block:

```toml
featureOres = ["othermod:ore_patch=othermod:some_ore"]
```

`othermod:ore_patch` now stops generating whenever `othermod:some_ore` is suppressed.

**`oreBlockOverrides`** places another mod's block instead of ours, for packs that want only one block per ore: `"peridot=othermod:peridot_ore"`.

## Melt colors

The crucible, the shaft furnace and the crystal press glow in the color of what they work on. Anything without a color of its own glows orange. If your datapack adds recipes for these machines, give their items a color in `data/realisticores/data_maps/item/melt_color.json`:

```json
{
  "values": {
    "othermod:brass_ingot": {"melt": "#e0b040", "glow": "#ffe080"}
  }
}
```

`melt` is the liquid, `glow` the light, flames and sparks above it. In the crucible and the shaft furnace, enter the result and the byproduct; in the press, the catalyst and the seed crystal.

## Supported mods

RealisticOres itself runs on NeoForge. Mods marked *Fabric* have no NeoForge version for 1.21.1; they run through [Sinytra Connector](https://modrinth.com/mod/connector) with the Forgified Fabric API.

- **Mythic Metals (Fabric), Soulslike Weaponry (Fabric), Forbidden Arcanus, Iron's Spells 'n Spellbooks:** their ores are replaced by ours, which grow in fitting deposits, craters and [ley lines](ley-lines.md). Our fantasy ores also grow without these mods; each has its own switch in the config. Most of the armor and tools of Mythic Metals accept only its own ingots. Use [Almost Unified](https://modrinth.com/mod/almost-unified) to make them accept ours.
- **JEI and EMI:** all machine recipes. JEI also shows the grains and ores of every deposit.
- **C2ME with Lithosphere:** chunks generate at half speed, with or without this mod, because of C2ME's density function compiler. Set `useDensityFunctionCompiler = false` in `config/c2me.toml`.

All resources carry the common `c:` tags.

[Back to the README](../README.md)

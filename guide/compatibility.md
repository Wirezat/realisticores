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

The crucible, the shaft furnace, the phlegethon forge and the crystal press glow in the color of what they work on. Anything without a color of its own glows orange. If your datapack adds recipes for these machines, give their items a color in `data/realisticores/data_maps/item/melt_color.json`:

```json
{
  "values": {
    "othermod:brass_ingot": {"melt": "#e0b040", "glow": "#ffe080"}
  }
}
```

`melt` is the liquid, `glow` the light, flames and sparks above it. In the three furnaces, enter the result and the byproduct; in the press, the catalyst and the seed crystal.

## Molten metals

Every metal of this mod that melts has a liquid, `realisticores:molten_<metal>`, with the tag `c:molten_<metal>`. All tags, here and below, use the common name of the metal. It differs from ours only for Truesilver: the liquid is `realisticores:molten_truesilver`, the tags are `c:molten_mythril`, `c:ingots/mythril` and `realisticores:equipment/mythril`. 10 mB are a nugget, 90 mB an ingot, 810 mB a block. A furnace gives a product out as a liquid if the item carries the tag `c:ingots/<metal>`, `c:nuggets/<metal>` or `c:storage_blocks/<metal>`, from any mod.

The molds make the items of this mod. To cast those of another mod, name them in `data/realisticores/data_maps/fluid/cast_items.json`:

```json
{
  "values": {
    "realisticores:molten_silver": {
      "nugget": "othermod:silver_nugget",
      "ingot": "othermod:silver_ingot",
      "block": "othermod:silver_block"
    }
  }
}
```

Equipment melts into one ingot if it is in the item tag `realisticores:equipment/<metal>`, for example `realisticores:equipment/iron`. By default, that is the vanilla equipment of iron and gold. Each furnace melts the metals its own recipes make.

A recipe of the type `realisticores:smelter` can take a liquid in place of its first ingredient. `primary_molten` names it with its amount in mB; the crucible is the only furnace with an inlet for it:

```json
"primary_molten": {"tag": "c:molten_copper", "amount": 270}
```

## Phlegethon forge

Recipes of the type `realisticores:smelter` run in the phlegethon forge with `"station": "phlegethon_forge"`. Two optional fields deal with the nether star:

```json
{
  "type": "realisticores:smelter",
  "station": "phlegethon_forge",
  "primary": {"item": "othermod:raw_mithril", "count": 4},
  "result": {"id": "othermod:mithril_ingot", "count": 4},
  "nether_star_count": 6,
  "time": 200
}
```

**`nether_star`**: with `true`, the recipe only runs while a nether star is in the forge. The default is `false`.

**`nether_star_count`**: how many results a run gives with a star in the forge. Without it, the star changes nothing. Use this field for a higher yield, not a second recipe with the same ingredient.

The forge burns what is in the item tag `realisticores:fuel/phlegethon_forge` and also has a burn time. By default, that is the blaze rod.

## Supported mods

RealisticOres itself runs on NeoForge. Mods marked *Fabric* have no NeoForge version for 1.21.1; they run through [Sinytra Connector](https://modrinth.com/mod/connector) with the Forgified Fabric API.

- **Mythic Metals (Fabric), Soulslike Weaponry (Fabric), Forbidden Arcanus, Iron's Spells 'n Spellbooks:** their ores are replaced by ours, which grow in fitting deposits, craters and [ley lines](ley-lines.md). Our fantasy ores also grow without these mods; each has its own switch in the config. Most of the armor and tools of Mythic Metals accept only its own ingots. Use [Almost Unified](https://modrinth.com/mod/almost-unified) to make them accept ours.
- **JEI and EMI:** all machine recipes. JEI also shows the grains and ores of every deposit.
- **C2ME with Lithosphere:** chunks generate at half speed, with or without this mod, because of C2ME's density function compiler. Set `useDensityFunctionCompiler = false` in `config/c2me.toml`.

All resources carry the common `c:` tags.

[Back to the README](../README.md)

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

`nugget` and `block` may be missing. The metal then has no such cast, and items with its tag for that form do not melt. Without a nugget, it leaves a furnace only in steps of 90 mB, so what stays behind cools down to whole ingots. Less than an ingot of it in the inlet of a furnace is lost when you break the block.

Equipment melts into one ingot if it is in the item tag `realisticores:equipment/<metal>`, for example `realisticores:equipment/iron`. By default, that is the vanilla equipment of iron and gold.

Each furnace melts ingots and equipment of the metals its own recipes make. To name the furnaces of a metal yourself, use `data/realisticores/data_maps/fluid/melts_in.json`:

```json
{
  "values": {
    "realisticores:molten_runite": {"phlegethon_forge": {"nether_star": true}},
    "realisticores:molten_lead": {"crucible": {}, "shaft_furnace": {}}
  }
}
```

An entry replaces everything the recipes say about that metal; `{}` means that no furnace melts it. Only the phlegethon forge can ask for a nether star.

A recipe of the type `realisticores:smelter` can take a liquid in place of its first ingredient. `primary_molten` names it with its amount in mB; the crucible and the phlegethon forge have an inlet for it on top, the shaft furnace has none:

```json
"primary_molten": {"tag": "c:molten_copper", "amount": 270}
```

### Metals of other mods

A mod adds its own metals in its constructor. It needs a dependency on `realisticores` with the ordering `AFTER`.

```java
MoltenMetals.create(modBus, "othermod", "brass", "brass",
        () -> new CastItems(BRASS_NUGGET.get(), BRASS_INGOT.get(), BRASS_BLOCK.asItem()));
MoltenMetals.add("cast_iron", "cast_iron",
        () -> new CastItems(Optional.empty(), CAST_IRON_INGOT.get(), Optional.empty()), () -> MOLTEN_CAST_IRON.get());
```

`create` makes the liquid `othermod:molten_brass` with its block and bucket, which look and behave like ours. Names, block state, bucket model and the tag `c:molten_brass` come from the other mod, and so does the colour of the ingot in `melt_color`. `add` takes a liquid that exists already and leaves it as it is. The second name is the one in the common tags; two metals with the same one stop the game at the start. A metal whose ingot or liquid does not exist is left out with a warning in the log.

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

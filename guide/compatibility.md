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

A metal is its name in the common tags, for example `brass`. Everything else follows from the tags, without code or a dependency on this mod:

| Part | Tag |
|---|---|
| Liquids | `c:molten_brass` |
| Ingot, required | `c:ingots/brass` |
| Nugget | `c:nuggets/brass` |
| Block | `c:storage_blocks/brass` |

Tundish, molds and furnaces know every metal that has a liquid and an ingot. This mod makes the liquid of each of its metals that melts, `realisticores:molten_<metal>`, and of copper, gold, iron and netherite. All tags use the common name of a metal. It differs from ours only for Truesilver: the liquid is `realisticores:molten_truesilver`, the tags are `c:molten_mythril`, `c:ingots/mythril` and `realisticores:equipment/mythril`.

**Several mods, one metal.** If more than one mod has molten brass, all of it counts as brass. Tundish and furnaces turn each of these liquids into the main liquid as it flows in, mB for mB, and only give out that one. A pipe that asks a tundish for another one gets nothing. The main liquid is ours; without one, it is a liquid made with `create`, see below, then the first id in alphabetical order.

**Amounts.** 10 mB are a nugget, 90 mB an ingot, 810 mB a block, whatever the other mod counts. If `othermod` pours 144 mB for an ingot, the molds here get more ingots out of its liquid. If your pack also lets players melt ingots back into that liquid, take it out of the tag, or metal comes from nothing.

### For packs

Every file here goes into a datapack.

**Connect or separate a liquid.** If a mod forgot the tag, add its liquid in `data/c/tags/fluid/molten_brass.json`. `remove` takes one out:

```json
{
  "values": ["othermod:molten_brass"],
  "remove": ["thirdmod:molten_brass"]
}
```

**Choose the items.** The molds make the items of this mod, and those of the game for copper, gold, iron and netherite; a netherite nugget is cast if another mod has one in `c:nuggets/netherite`. For a metal without any of these items, they take those of the mod the main liquid comes from, then the first id in alphabetical order. To name others, use `data/realisticores/data_maps/fluid/cast_items.json`:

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

`nugget` and `block` may be missing. The metal then has no such cast, and items with its tag for that form do not melt. Without a nugget, it leaves a furnace only in steps of 90 mB, so what stays behind cools down to whole ingots. Less than an ingot of it in the inlet of a furnace is lost when you break the block. The file does not replace the tag of the ingot, which a metal always needs.

**Choose the furnaces.** Each furnace melts ingots and equipment of the metals its own recipes make. A metal of another mod that no furnace makes, not even as a byproduct, melts in the phlegethon forge without a nether star. To name the furnaces yourself, use `data/realisticores/data_maps/fluid/melts_in.json`:

```json
{
  "values": {
    "realisticores:molten_runite": {"phlegethon_forge": {"nether_star": true}},
    "realisticores:molten_lead": {"crucible": {}, "shaft_furnace": {}}
  }
}
```

An entry replaces everything the recipes say about that metal; `{}` means that no furnace melts it. Only the phlegethon forge can ask for a nether star.

In both files, you may name any liquid of the metal. If several have an entry, the one of the main liquid counts.

**Equipment** melts into one ingot if it is in the item tag `realisticores:equipment/<metal>`, for example `realisticores:equipment/iron`. By default, that is the vanilla equipment of iron and gold.

**Raw ore** needs a recipe. Its result is the ingot, which runs out as a liquid as soon as a tundish or a pipe is connected:

```json
{
  "type": "realisticores:smelter",
  "station": "crucible",
  "primary": {"item": "othermod:raw_brass", "count": 4},
  "result": {"id": "othermod:brass_ingot", "count": 4},
  "time": 200
}
```

With this recipe, the crucible also melts brass ingots and the phlegethon forge no longer does.

**A liquid as an ingredient.** `primary_molten` takes the place of the first ingredient and names the liquid with its amount in mB. The crucible and the phlegethon forge have an inlet for it on top, the shaft furnace has none:

```json
"primary_molten": {"tag": "c:molten_copper", "amount": 270}
```

Name the tag, not a single liquid, so that recipe viewers show all of them.

**All of it by hand.** These four files set everything for brass: the tag `c:molten_brass` with the liquid, an entry in `cast_items` with nugget, ingot and block, an entry in `melts_in` with the furnaces, and the recipe for the raw ore:

```json
// data/c/tags/fluid/molten_brass.json
{"values": ["othermod:molten_brass"]}

// data/realisticores/data_maps/fluid/cast_items.json
{"values": {"othermod:molten_brass": {
  "nugget": "othermod:brass_nugget", "ingot": "othermod:brass_ingot", "block": "othermod:brass_block"}}}

// data/realisticores/data_maps/fluid/melts_in.json
{"values": {"othermod:molten_brass": {"crucible": {}}}}

// data/othermod/recipe/brass_from_raw.json
{"type": "realisticores:smelter", "station": "crucible", "time": 200,
  "primary": {"item": "othermod:raw_brass", "count": 4}, "result": {"id": "othermod:brass_ingot", "count": 4}}
```

Leave out the lines with `//`, they only name the files.

### For mods

**Your mod has a liquid.** Set the tags from the table above. That is all.

**Your mod has no liquid.** Let this mod make one. Call `create` in the constructor of your mod, which needs a dependency on `realisticores` with the ordering `AFTER`:

```java
MoltenMetals.create(modBus, "othermod", "brass");
```

It makes the liquid `othermod:molten_brass` with its block and bucket, which look and behave like ours. The items come from the tags. To set them yourself, use the long form with the id, the name in the common tags and the items:

```java
MoltenMetals.create(modBus, "othermod", "brass", "brass",
        () -> new CastItems(BRASS_NUGGET.get(), BRASS_INGOT.get(), BRASS_BLOCK.asItem()));
```

If another mod makes the same metal, both liquids count. A metal without an ingot is left out with a warning in the log. Your mod brings these files:

```json
// assets/othermod/blockstates/molten_brass.json
{"variants": {"": {"model": "realisticores:block/molten_metal"}}}

// assets/othermod/models/item/molten_brass_bucket.json
{"parent": "minecraft:item/generated", "textures": {"layer0": "othermod:item/molten_brass_bucket"}}

// assets/othermod/lang/en_us.json
{"block.othermod.molten_brass": "Molten Brass", "item.othermod.molten_brass_bucket": "Molten Brass Bucket"}

// data/c/tags/fluid/molten_brass.json
{"values": ["othermod:molten_brass", "othermod:flowing_molten_brass"]}

// data/realisticores/data_maps/item/melt_color.json
{"values": {"othermod:brass_ingot": {"melt": "#e0b040", "glow": "#ffe080"}}}
```

Add the picture of the bucket as `assets/othermod/textures/item/molten_brass_bucket.png`. The liquid itself needs none: it takes our texture in the `melt` color. Do not forget the tag. Without it, recipes that ask for `c:molten_brass` do not take your liquid.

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

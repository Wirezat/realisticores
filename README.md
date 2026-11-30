<h1 align="center">RealisticOres</h1>

<p align="center">
  <img src=".github/assets/items.png" alt="Natural diamond, peridot, pyrope, chromite, ilmenite, graphite, bort, anthracite, lignite, raw uranium, pyrite, sal ammoniac, raw siderite, malachite, azurite, chalcopyrite, chalcocite, molybdenite, tourmaline, raw limonite, ochre, wad, vivianite, the pyrite striker and the iron pan" width="600">
</p>

<p align="center">
  <strong>Ores sit in deposits that form the way the real ones do.</strong><br>
  Diamonds in kimberlite pipes, coal in sedimentary basins, copper in porphyry, early iron in wet lowlands. Read the land, pan the rivers, follow the trail.
</p>

<p align="center">
  <a href="https://github.com/Wirezat/realisticores/actions/workflows/build.yml"><img src="https://github.com/Wirezat/realisticores/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat" alt="Minecraft 1.21.1">
  <img src="https://img.shields.io/badge/NeoForge-21.1-E04E14?style=flat" alt="NeoForge 21.1">
  <img src="https://img.shields.io/badge/license-MIT-blue?style=flat" alt="License: MIT">
</p>

---

Vanilla ores come as scattered blobs that tell you nothing. In RealisticOres an ore belongs to a **deposit**: a body of rock with zones, a shape and a story you can read from the surface. Find the deposit and you find the ore. Every deposit and every ore can be switched in the config.

## Deposits

### Kimberlite pipes

<img src=".github/assets/kimberlite.png" alt="Pyrope dirt, weathered, volcaniclastic, breccia, kimberlite, serpentinized kimberlite, peridotite, diamond ore, bort ore, graphite ore, peridot ore" width="704">

Pipes cluster in fields on old continental crust. Each pipe narrows with depth and changes facies from top to bottom: weathered kimberlite at the surface, volcaniclastic kimberlite and breccia in the crater, hypabyssal kimberlite and serpentinized kimberlite below, all wrapped in mantle peridotite.

| Ore | Zones | Share |
| --- | --- | --- |
| `diamond` | breccia, kimberlite, serpentinized, volcaniclastic, weathered | 0.0015, scaled by pipe grade |
| `bort` | same as diamond | 0.004, scaled by pipe grade |
| `graphite` | breccia, kimberlite, serpentinized, peridotite | 0.004 |
| `peridot` | peridotite | 0.15 |

About half of all pipes are barren, a third poor, the rest rich. A natural diamond is its own item. It counts as a diamond everywhere (tags, beacon, anvil repair, villager trades), while the vanilla diamond becomes the *synthetic diamond* that comes out of the [crystal press](#crystal-press).

The soil over a pipe holds its weathered-out garnets: in patches, dirt and grass over the pipe turn to pyrope dirt and pyrope grass, speckled with dark red pyrope grains. Dug with a shovel, they sometimes give a pyrope.

### Coal basins

<img src=".github/assets/coal.png" alt="Coaly dirt, shale, rust-stained shale, black shale, pyrite ore, coal seam, anthracite seam, lignite seam, mudstone, ironstone ore, blackband ironstone, fireclay, clinker, sal ammoniac crust" width="720">

Basins come in three ranks: hard coal, lignite and anthracite. Seams fill whole layers between shale, mudstone and fireclay. Coaly soil and loose coal pieces mark where a seam comes up under the surface.

| Ore | Zones | Share |
| --- | --- | --- |
| `coal`, `lignite`, `anthracite` | their seams | whole layer |
| `uranium` | sandstone at the roll front | 0.35 |
| `pyrite` | black shale | 0.03 |
| `sal_ammoniac` | seam fires | 0.3 |
| `siderite` | shale, mudstone, blackband bed | 0.04 |

What else lies in a basin, and how to read it:

- **Sandstone and uranium.** A lens of sandstone lies above each seam. Near the rim it is oxidized and red, further in it is yellow. Uranium sits in a narrow band of yellow sandstone right inside this colour change, the roll front. Follow the red sandstone inwards and dig where it turns yellow.
- **Pyrite.** Black shale lies directly above every hard coal and anthracite seam, and a share of it holds pyrite nests. Lignite basins have no black shale and no pyrite.
- **Ironstone.** Shale and mudstone hold flat nests of clay ironstone. On the topmost hard coal seam lies, in places, a one-block bed of blackband ironstone that drops raw siderite and sometimes coal. Where shale comes up under the soil it is rust-stained: dig there. Siderite counts as iron for other mods (`c:ores/iron`, `c:raw_materials/iron`) and smelts to iron ingots.
- **Seam fires and sal ammoniac.** Here and there a hard coal or lignite outcrop burns. The seam glows, smokes and hurts like magma, the rock above is baked to red clinker, and sal ammoniac crusts the clinker at the surface.

Sandstone, black shale and seam fires are part of every basin, whether or not their ores are switched on.

Every find has a use without other mods: raw uranium tints glass a glowing lime green like uranium glass, sal ammoniac is a nitrogen fertilizer and gives bone meal, fireclay fires to bricks, and rust-stained shale sometimes yields ochre when mined with a pickaxe.

### Porphyry copper

<img src=".github/assets/porphyry.png" alt="Gossan, gold ore, bleached porphyry, malachite, azurite and chalcopyrite ore, phyllic rock, chalcocite, pyrite and chalcopyrite ore, propylite, potassic porphyry, chalcopyrite and molybdenite ore, porphyry, tourmaline breccia, chalcopyrite ore" width="720">

Porphyry deposits form in groups on high ground, like a stretch of a porphyry belt. Each one is a stock of porphyry wrapped in shells of altered rock: potassic porphyry around a barren core, phyllic rock outside it and a wide halo of green propylite. Breccia vents of tourmaline breccia and steep porphyry dikes cut through the stock, and the whole body can lean.

The top has been weathered. Rain leached the copper out of the upper rock and carried it down, so the profile reads from the surface:

| Zone | Rock | Ores |
| --- | --- | --- |
| Gossan | rusty gossan | gold |
| Leached cap | bleached porphyry | none |
| Oxide zone | bleached porphyry | malachite, azurite, leached chalcopyrite at its base |
| Cementation zone | phyllic rock | chalcocite, the richest copper ore |
| Potassic shell | potassic porphyry | chalcopyrite, molybdenite |
| Phyllic shell | phyllic rock | chalcopyrite, pyrite |
| Breccia vents | tourmaline breccia | chalcopyrite |

Erosion has cut each deposit to a different depth. Slightly eroded ones still hide the potassic dome under a thick cap, deeply eroded ones have lost most of their weathered top and expose the core. Patches of gossan and coarse dirt in the soil mark a cap below. Copper sits in a ring around the barren core: the weathered ores lie above that ring and thin out toward the rim, and molybdenite stays deep in the potassic shell.

All copper ores count as copper for other mods (`c:ores/copper`) and smelt to copper ingots; gossan gold drops gold nuggets. While enabled, they suppress vanilla copper and gold ores.

### Bog iron

<img src=".github/assets/bog_iron.png" alt="Ochre dirt, bog iron ore, clay ironstone ore, vivianite ore, lake iron ore, wad ore, mud pyrite ore" width="496">

Where iron-rich groundwater meets air just below the surface, it precipitates as limonite. Bog iron forms in wet lowland close to sea level: meadows, river plains, swamps and mangroves, in any climate except dry ones. It is spread over the land rather than gathered at sites: almost every wet lowland has some, every patch is small, and some regions are richer than others.

| Form | Where | Ores |
| --- | --- | --- |
| Crust | 1 to 2 blocks under the sod, at rare outcrops on the surface; in swamps, mangroves and rivers also under up to 2 blocks of water | bog iron ore, grassy bog iron ore at outcrops |
| Clay layer | below the crust | clay ironstone, vivianite |
| Lake ore | top block of the bed of shallow lakes and rivers, up to 4 blocks deep, in lake mud | lake iron ore, wad |
| Lake mud | below the lake ore | pyrite |

The crust shows itself: ochre dirt and ochre grass stain the soil above it, limonite pieces lie on the ground, and a faint iridescent iron sheen floats on the water over lake ore and swamp crust. The sheen regrows on still water above bog iron or lake iron ore, even ore you sink yourself.

Bog iron, lake iron ore and grassy bog iron ore are dug with a shovel and drop raw limonite, which counts as iron (`c:raw_materials/iron`) and smelts to iron ingots. Every find has a use without other mods: ochre makes yellow dye and, smelted, red dye; wad makes black dye and tints glass purple; vivianite makes blue dye; pyrite and flint make a pyrite striker that lights fires like flint and steel. Wad also counts as manganese for other mods (`c:raw_materials/manganese`).

### Iron formations

<img src=".github/assets/iron_formation.png" alt="Red earth, quartzite, jaspilite, hematite ore, tiger's eye ore, taconite, magnetite ore, taconite siderite ore, pyrolusite ore, braunite ore" width="712">

Banded iron formations are layers of iron oxide and chert laid down in the early oceans, hundreds of metres thick and the largest iron source on Earth. Here they are rare and huge: a single tilted layer on the old cratons that also hold the kimberlite pipes, about one per 100 km². It meets the surface along a belt 600 to 1,200 blocks long and dips 5 to 15 degrees into the ground down to Y -50. Faults cut the layer and shift it up or down, so the outcrop jumps sideways.

| Part | Where | Rock | Ores |
| --- | --- | --- | --- |
| Rich cap | iron layer down to about 25 blocks below the ground | jaspilite | hematite in bands, tiger's eye |
| Taconite | iron layer deeper down | taconite | magnetite in bands, siderite |
| Manganese layer | in about a third of the formations, right above the iron | black shale | pyrolusite near the surface, braunite deeper |
| Footwall | below the iron | quartzite | none |
| Hanging wall | on top | black shale | pyrite |

Red earth and red grass stain the soil over the rich cap. Raw hematite from the cap smelts to an iron ingot; raw magnetite from the taconite gives five iron nuggets, half as much. Hematite also makes red dye, pyrolusite and braunite make black dye, pyrolusite tints glass purple, and tiger's eye is an ornamental stone with its own armor trim colour. Hematite and magnetite count as iron for other mods (`c:raw_materials/iron`), pyrolusite and braunite as manganese (`c:raw_materials/manganese`).

## Prospecting

Kimberlite pipes shed **indicator minerals** that rivers and erosion carry away from the pipe. Each travels a different distance, so what you find tells you how close you are:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Pyrope garnet | 400 blocks | a pipe is somewhere upstream |
| Chromite | 300 blocks | getting closer |
| Ilmenite | 120 blocks | the pipe is near |

The colour of the pyrope also hints at the grade of the pipe it came from.

Porphyry copper deposits sit on high ground, and streams wash their grains down into the valleys:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Tourmaline | 500 blocks | a deposit is somewhere upstream |
| Gold nugget | 250 blocks | getting closer |
| Chalcopyrite | 80 blocks | the deposit is near |

Iron formations shed grains from every few hundred blocks of their belt:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Raw magnetite | 800 blocks | a formation is somewhere upstream |
| Raw hematite | 400 blocks | getting closer |
| Pyrolusite | 90 blocks | the belt is near and carries manganese |

Where a trail meets water (a river bed, a lake shore, the coast) or steep ground suddenly flattens, the heavy grains settle into **placers**: gravel and sand rich in one mineral, more of it close to the deposit.

<img src=".github/assets/placers.png" alt="Gold-bearing gravel and sand, ilmenite gravel and sand, diamond-bearing gravel and sand, magnetite gravel and sand" width="568">

| Placer | Deposit | Washing gives |
| --- | --- | --- |
| Gold-bearing Gravel, Gold-bearing Sand | porphyry copper | 2 to 5 gold nuggets |
| Ilmenite Gravel, Ilmenite Sand | kimberlite | 1 to 3 ilmenite |
| Diamond-bearing Gravel, Diamond-bearing Sand | kimberlite, rare | 1 natural diamond |
| Magnetite Gravel, Magnetite Sand | iron formation | 1 to 3 raw magnetite |

Mined, a placer drops its gravel or sand; with Silk Touch it drops itself. Washed with the pan it gives its mineral and one gravel or sand and is used up, Silk Touch or not. A placer turns off with the ore switch of its mineral.

- **Iron pan.** Fill it with water and use it on sand, gravel or dirt. It washes the sediment, weighs the indicator grains it finds and keeps them. Efficiency washes faster, Fortune collects more grains, Silk Touch leaves the block in place for half the yield.
- **Trail Sense.** An enchantment for the pan, found as a book in shipwreck and buried treasure. After a wash, a trail of ghostly flames leads from the panning spot toward the source of the grains.
- **Kimberlite map and porphyry map.** Sold by cartographers, found in mineshafts and desert pyramids. Used, each turns into a map to a trail point of the nearest kimberlite field or porphyry copper deposit.

## Crystal press

A fuel-burning block that presses graphite into synthetic diamond. Five slots: material, catalyst, fuel, output and a seed crystal.
Real diamonds are rare, and Minecraft needs plenty of them. But don't worry: a lab diamond always shows its name, so you will notice when someone tries to pass one off as natural!

| Material | Catalyst | Result | Time (burning fuel) |
| --- | --- | --- | --- |
| 9 graphite or 1 graphite block | iron ingot | 1 diamond | 4 min |
| 4 graphite blocks (or 36 graphite) | chromite | 6 diamonds | 18 min |
| 4 graphite blocks (or 36 graphite) | ilmenite | 9 diamonds | 27 min |

A **seed crystal** speeds the press up: bort (8 uses, double speed) or a natural diamond (16 uses, four times the speed, double yield). Graphite also comes from blasting coal or anthracite blocks.

## Configuration

Configs live in `config/realisticores/` and reload while the game runs; changes apply to newly generated chunks. Every value is documented in the files themselves.

- **`main.toml`** has a section per deposit under `[deposits]`: `enabled` switches the deposit, and one switch per ore decides which ores it carries (all on by default). A deposit that is on always forms with its rocks and soils; a switched-off ore is replaced by plain rock, so the deposit stays whole: with diamonds off, kimberlite pipes still form, just without diamonds. Ores shared by several deposits, like pyrite or siderite, are switched per deposit.
- **`[placer]`** in `main.toml` switches placers and sets how thin a trail may get before none form and how a slope break is measured. Share and yield of each placer mineral are set in the deposit data.
- **One file per deposit** sets its shape, size, rarity and how much of each zone becomes ore.

## Commands

`/locate realisticores <target>` finds the nearest deposit, like the vanilla locate command. Targets: `kimberlite_pipe`, `hard_coal`, `lignite`, `anthracite`, `porphyry`, `bog_iron`, `iron_formation`. A deposit that is switched off is reported as not found.

## Compatibility

- **Ore suppression.** Enabling an ore removes the natural generation of every overworld ore with the same tag, from vanilla and from other mods. Enabling `coal` removes vanilla coal ore and anything else in `c:ores/coal`; enabling `uranium` removes other mods' uranium ores. Metal ores also suppress their metal: copper ores `c:ores/copper`, gossan gold `c:ores/gold`, bog iron, lake iron, siderite, hematite and magnetite `c:ores/iron`, wad, pyrolusite and braunite `c:ores/manganese`. The large vanilla iron and copper veins lose their ore and raw blocks as well. Other dimensions are left alone.
- **`suppressedOres`** in `main.toml` suppresses further ores, by block id or tag (`#c:ores/tin`).
- **`exemptMods`** in `main.toml` keeps mods out of the suppression by tag: their ore features and ore blocks generate as usual. Block ids listed in `suppressedOres` are still suppressed. Default: `alexscaves`, `spectrum`.
- **`oreBlockOverrides`** places another mod's block instead of this mod's ore while the ore is enabled, e.g. `peridot=othermod:peridot_ore`.
- **Tags.** Every resource carries the common `c:` tags (`c:ores/*`, `c:gems/*`, `c:raw_materials/*`, `c:storage_blocks/*`). Gems and ornamental stones (natural diamond, peridot, pyrope, malachite, azurite, pyrite) are armor trim materials; raw ores and coals are not, as in vanilla.
- **JEI and EMI** show the crystal press recipes. JEI also shows, under Prospecting, which grains each deposit sheds and how far they travel. Both are optional.
- **Creative tab.** One tab with a subtab per section: Prospecting, Kimberlite Pipe, Coal Basin and Porphyry Copper. The subtabs come from [Fractal](https://github.com/DaFuqs/Fractal), which ships inside the jar, so there is nothing extra to install.

## Building from source

Requires JDK 21. The Gradle wrapper does the rest.

```sh
./gradlew build      # compile, checkstyle and tests; jar in build/libs
./gradlew runData    # regenerate src/generated/resources after changing datagen
./gradlew runClient  # dev client
```

Generated resources (loot, recipes, tags, trim materials, simple models) are checked in. CI fails if `runData` would change them.

## License

[MIT](LICENSE)

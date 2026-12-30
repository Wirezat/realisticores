<h1 align="center">RealisticOres</h1>

<p align="center">
  <img src=".github/assets/items.png" alt="Natural diamond, anthracite, lignite, chalcopyrite, malachite, raw limonite, raw hematite, raw magnetite and a pan" width="640">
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

<img src=".github/assets/kimberlite.png" alt="Pyrope dirt, weathered kimberlite, kimberlite breccia, kimberlite, peridotite, diamond ore, peridot ore, graphite ore" width="568">

Pipes cluster in fields on old continental crust and narrow with depth. Diamond, bort and graphite sit in the kimberlite, peridot in the mantle rock around it, and about half the pipes are barren. Pyrope dirt marks the soil over a pipe. A natural diamond counts as a diamond everywhere; the vanilla diamond becomes the synthetic diamond from the [crystal press](#crystal-press). [Details](guide/kimberlite-pipes.md)

### Coal basins

<img src=".github/assets/coal.png" alt="Coaly dirt, shale, coal seam, anthracite seam, lignite seam, black shale pyrite ore, blackband ironstone, sal ammoniac crust" width="568">

Basins of hard coal, lignite or anthracite hold whole seams between shale, mudstone and fireclay. Coaly soil and loose coal pieces mark where a seam comes up. Around the seams lie uranium at the roll front of the sandstone, pyrite in black shale, ironstone for iron, and burning seams crusted with sal ammoniac. [Details](guide/coal-basins.md)

### Porphyry copper

<img src=".github/assets/porphyry.png" alt="Gossan, gossan gold ore, bleached porphyry, malachite ore, azurite ore, chalcocite ore, potassic chalcopyrite ore, tourmaline breccia" width="568">

Groups of porphyry stocks on high ground, wrapped in shells of altered rock. Weathering leached the top: under rusty gossan with gold lie malachite and azurite, then chalcocite, the richest copper ore, and chalcopyrite with molybdenite deeper down. Patches of gossan in the soil mark a cap below. [Details](guide/porphyry-copper.md)

### Bog iron

<img src=".github/assets/bog_iron.png" alt="Ochre dirt, bog iron ore, clay ironstone ore, vivianite ore, lake iron ore, wad ore, mud pyrite ore" width="496">

Early iron from wet lowlands near sea level. A crust of bog iron lies just under the sod, lake ore on the bed of shallow lakes and rivers. Ochre soil, limonite pieces and an iron sheen on the water give it away. Dug with a shovel, roasted, smelted and forged, it becomes iron. [Details](guide/bog-iron.md)

### Iron formations

<img src=".github/assets/iron_formation.png" alt="Red earth, quartzite, jaspilite, hematite ore, tiger's eye ore, taconite, magnetite ore, pyrolusite ore" width="568">

Rare, huge tilted layers on the old cratons, the deep iron source. A rich hematite cap with tiger's eye lies under red earth; deeper down, taconite holds magnetite. A third of the formations carry manganese above the iron, and faults shift the outcrop sideways. [Details](guide/iron-formations.md)

### Granite greisen

<img src=".github/assets/granite_greisen.png" alt="Greisen, greisen cassiterite ore, vein quartz, vein quartz wolframite ore, skarn, skarn scheelite ore, marble, marble lapis lazuli ore" width="568">

The early tin. Granite domes in hilly ground carry a cap of grey greisen with cassiterite, wolframite, fluorite, topaz and lithium mica, and a swarm of steep quartz veins rising above it, rich in tin. Some domes are barren, some rich; the more cassiterite in the pan, the richer. A fifth hold a skarn lens with marble, the only lapis ore while lapis is on. [Details](guide/granite-greisen.md)

### Ore veins

<img src=".github/assets/ore_veins.png" alt="Sinter, sinter cinnabar ore, bleached andesite, bleached andesite cinnabar ore, vein quartz cinnabar ore, vein quartz gold ore, vein quartz silver ore, vein quartz galena ore" width="568">

The only redstone. Swarms of steep quartz veins under an andesite cover in hilly ground, graded by depth: cinnabar (redstone) and stibnite near the top, gold and silver below, galena and sphalerite deep in the deepslate. White sinter terraces with hot-spring pools and bleached andesite mark the vein heads. Some districts are barren in gold and silver, some rich; the more gold in the pan, the richer. [Details](guide/ore-veins.md)

### Laterite

<img src=".github/assets/laterite.png" alt="Laterite dirt, laterite iron ore, mottled clay, bauxite ore, saprolite, nickel limonite ore, asbolane ore, garnierite ore" width="568">

The only aluminium and the early nickel and cobalt, from the weathered skin of the tropics. Flat savanna and jungle plateaus from Y 76 carry red laterite soil over an iron crust, then bauxite in lenses towards the plateau centre, mottled clay and saprolite. Over an ophiolite massif it turns into nickel laterite: nickel limonite with black asbolane (cobalt), green garnierite below. Bare red crust and loose limonite pieces give it away. [Details](guide/laterite.md)

### Ophiolite massifs

<img src=".github/assets/ophiolite.png" alt="Serpentinite, peridotite, chromitite, serpentine saprolite, garnierite ore" width="352">

Slivers of old ocean floor pushed onto the land: lenses of dark green serpentinite around a peridotite core, worldwide and four times as common near savanna or jungle. Three in ten hold small chromitite lenses in the core and shed chromite and osmiridium, the source of osmium and iridium, into the pan. Nickel forms only where a massif lies under a laterite plateau. Barren coarse soil and serpentinite outcrops mark them. [Details](guide/laterite.md#ophiolite-massifs)

### Mafic intrusions

<img src=".github/assets/mafic.png" alt="Gabbro, magnetitite, norite, platinum reef ore, peridotite, chromitite, massive pyrrhotite, pentlandite ore" width="568">

Chromium, platinum, vanadium and the deep nickel. Shallow bowls of layered rock on the old cratons, 100 to 200 blocks across: massive sulfide with pentlandite, chalcopyrite and cobaltite on the floor, peridotite with two chromitite layers, norite with a thin platinum reef, gabbro with two magnetitite layers on top. The layers reach the surface as rings at the rim; rock ribs, gossan, loose ore pieces and chromite in the pan lead there. [Details](guide/mafic-intrusions.md)

### Evaporite basins

<img src=".github/assets/evaporite.png" alt="Anhydrite, rock salt, sylvite ore, gypsum, native sulfur ore, black shale, calcite emerald ore" width="496">

Salt, potash, gypsum and sulfur from dried-up seas under deserts and badlands. Deep below lie flat layers of calcite, anhydrite, rock salt and sylvite. Mushroom-shaped salt domes rise from them, capped by anhydrite, gypsum and calcite with native sulfur; some break through as salt glaciers. Basins folded at the foot of mountains hold the only emeralds: in calcite veins through black shale. Gypsum patches in the sand give a dome away. [Details](guide/evaporite-basins.md)

### Salt pans

<img src=".github/assets/salt-pan.png" alt="Salt crust, lithium salt crust, nitratine crust, gypsum" width="280">

Level white crusts on flat desert lowland near sea level, over a thin layer of gypsum. Near the sea they are plain salt; inland pans also hold patches of lithium salt and nitratine, the source of saltpeter. The ground is levelled where a pan lies, with a gentle bank around it. [Details](guide/evaporite-basins.md#salt-pans)

### Beach placers

<img src=".github/assets/beach-placer.png" alt="Heavy mineral sand, block of zircon, block of monazite" width="208">

Dark layers of heavy mineral sand in beach and dune sand, but only on some coasts: lenses along the shore, one block thick, up to three layers deep. Washed with the pan, the sand gives ilmenite, zircon and monazite. [Details](guide/beach-placers.md)

### Impact craters

Meteoric iron, and with fantasy mods their star metals. Old meteorite craters on land, never in oceans or rivers: small ones 15 to 30 blocks across, five per 100 km² of land, a shallow bowl with a rim; large ones 60 to 90 blocks across, one per 200 km² of land, with a central peak. Impact breccia lines the bowl under a crust of impact melt glass; the meteorite lies below. The impact angle shapes the crater: steep impacts leave a round bowl with ejecta rays all around and the meteorite under the centre; oblique ones a higher rim downrange, no ejecta behind, a short furrow on the approach side and the meteorite shifted under the high rim; grazing ones an elongated bowl, butterfly ejecta across the flight and a long furrow with meteorite splinters just under the ground. Meteoric iron dust drifts downrange in the pan.

### Ley lines

Fantasy ores only, so they form only while Forbidden Arcanus, Mythic Metals or Soulslike Weaponry is loaded, and never while the impact craters are switched off. Every large crater on land sends out three to five straight lines, 6 to 10 km long. A line is a band of ley stone five blocks wide, from the ground down to Y −32, through natural ground (stone, soil, sand, gravel, clay, terracotta, sandstone, calcite and the rocks of every deposit, but not ice or snow) and the breccia and melt glass of its crater; caves cut it. Runic stone takes 4 % of the band. Every 200 blocks a hollow geode lies deep in the band, its wall half arcane crystal. Nodes sit at the crater centres and where lines of different craters cross. Around every node stands a ring of 8 to 13 standing stones of ley stone, 8 to 14 blocks out, 2 to 5 blocks high, some two blocks wide. Within 32 blocks of a node runic stone is three times as common; within 24 blocks runite ore grows in the eight blocks under the top of the band, and lunar ore in the top block of the band under open sky and on top of the standing stones. Lunar ore is dark by day, glows at night and brightest at full moon. Runite ore drops one raw runite even with silk touch and turns into depleted runite rock, which drops nothing, resists explosions like obsidian and grows back into runite ore after about four hours in a chunk near a player. With Soulslike Weaponry, where a line runs under packed ice, blue ice or snow blocks on land, it opens into a frost rift two to four blocks wide and 10 to 25 deep, its walls crusted with verglas. Within 16 blocks of a line the fantasy ores of every other deposit are twice as common; the ores of the craters and of the lines themselves are not.

## Prospecting

Deposits shed **indicator minerals** that erosion carries downhill. Wash sediment with the pan: which grains you find, and how many, tell you how close the source is. Grains show how far they came: gold is angular near its source, rounded further on and flattened to flakes far away; cassiterite goes from angular to rounded. Pyrope keeps its colour, which tells the grade of its pipe. Where a trail meets water or steep ground flattens, heavy grains settle into **placers**: gravel and sand rich in gold, native platinum, osmiridium, ilmenite, magnetite, chromite, diamond, pyrope, cassiterite, wolframite, topaz or cinnabar. Mined, a placer drops plain gravel or sand, with Silk Touch itself; washed, it gives its mineral. Under water, placers glitter in the colour of their mineral, and the sparks rise to the surface. Each deposit's details list its indicators and placers.

<img src=".github/assets/placers.png" alt="Gold-bearing gravel and sand, ilmenite gravel and sand, diamond-bearing gravel and sand, magnetite gravel and sand" width="568">

- **Pans.** Eight tiers: wood, stone, bronze, iron, steel, gold, diamond and netherite. Tiers differ in durability and washing speed like vanilla tools, never in what they find. Fill a pan with water and use it on sand, gravel or dirt. Its icon shows how much water is left, and the water sloshes with every step, turn and jump. It washes the sediment, which circles in the pan in the colour of its block, weighs the indicator grains it finds and keeps them. A wash with grains uses up the block and wears the pan a little; a wash without grains costs only the water. Repair a pan with its material like any tool. Efficiency washes faster, Fortune collects more grains, Silk Touch leaves the block in place for half the yield.
- **Trail Sense.** An enchantment for the pan, found as a book in shipwreck and buried treasure. After a wash, a trail of ghostly flames leads from the panning spot toward the source of the grains.
- **Survey maps.** One for every deposit except bog iron. Sold by cartographers, found in mineshafts and desert pyramids. Used, a map shows the first sign of a deposit nearby, never the deposit itself. A cross marks a spot to wash: iron formations, granite greisen, kimberlite, mafic intrusions, ophiolite, ore veins, porphyry copper and impact craters. A ring holds a sign you can see somewhere inside: beach placers, coal basins, evaporite basins, laterite, ley lines and salt pans. The map of a deposit that is switched off finds nothing: cartographers do not sell it, but chests may still hold it, such as the ley line map without a fantasy ore mod.
- **Advancements.** A tab of its own with one advancement for the first find in every deposit, more for special finds, panning and machines, and a collection of all fourteen deposits that have a survey map. A find counts when you mine a block that only this deposit places, with a tool that harvests it. Advancements give no reward and lock nothing.

## Metals

No metal ore of this mod turns into an ingot in the furnace. Ores give nuggets, and better furnaces win more of them:

- **Campfire and smoker.** Roast sulfide ores, limonite and siderite.
- **Crucible.** Smelts copper, tin, silver, gold and more, and alloys bronze and steel.
- **Shaft furnace.** Smelts iron ore to iron bloom, and lead, nickel and chalcopyrite.
- **Bronze anvil.** Forges iron bloom and meteoric iron into iron ingots without experience, as every anvil does, and wears down in the same stages as a vanilla anvil.

Copper comes first, then tin, bronze and iron. All recipes are in the [guide](guide/metals.md).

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

**`client.toml`** holds what only you see: `panAnimation` switches the moving water and sediment in the pan and its sloshing sound.

Everything else is in **`main.toml`**; depth, thicknesses and inner structure of the deposits are fixed.

- **`[deposits]`** has a section per deposit: `enabled` switches the deposit, and one switch per ore decides which ores it carries (all on by default). A deposit that is on always forms with its rocks and soils; a switched-off ore is replaced by plain rock or its replacement block, so the deposit stays whole: with diamonds off, kimberlite pipes still form, just without diamonds. Ores shared by several deposits, like pyrite or siderite, are switched per deposit.
- **`abundance`** in each deposit section sets how often the deposit forms, as a factor on its realistic frequency (0.01 to 10). Laterite only gets rarer: every fitting tropical plateau already carries a profile.
- **`size`** in each deposit section but laterite sets the lateral size of a single deposit (0.5 to 2). Thicknesses, depths and the number of deposits per area stay; inner parts keep their density, so the ore mix stays the same. Laterite takes its extent from the plateau. What the two factors change per deposit:

  | Deposit | `abundance` | `size` |
  | --- | --- | --- |
  | Kimberlite pipes | fields per area | field radius, pipe spacing, pipe diameter |
  | Coal basins | basins per area | basin radius and outline, faults |
  | Porphyry copper | groups per area | spacing in the group, deposit radius up to 1.6 times |
  | Bog iron | share of the lowland with crust and lake ore | patch size; both shares with the area |
  | Iron formations | belts per area | belt length, faults |
  | Granite greisen | groups per area | dome and cap radius, spacing, vein count and length |
  | Ore veins | groups per area | district radius, spacing, vein count and length |
  | Laterite | share of the plateaus with a profile, only below 1 | none |
  | Ophiolite massifs | massifs per area | massif diameter and outline; chromitite lenses with the area |
  | Mafic intrusions | intrusions per area | intrusion radius and outline, vein count and length |
  | Evaporite basins | basins per area | basin radius and outline, emerald faults; salt domes with the area |
  | Salt pans | share of the flat dry lowland in pans | patch size; share with the area |
  | Beach placers | share of the coast with heavy mineral sand | lens length along the coast; lens share with the area |
  | Impact craters | craters per area, both sizes | crater diameter with depth, rim and central peak; meteorite size stays |

- **Refining.** `osmium` and `iridium` under `[deposits.ophiolite]` switch the recipes that win raw osmium and raw iridium from osmiridium; a recipe that is off is missing after the next `/reload`.
- **`[placer]`** switches placers.
- **Deposit data.** An ore in `data/realisticores/ores/*.json` may list `requires`: mod ids of which one must be loaded, or the ore counts as switched off. The share of each mineral in its zones and the block placed while its ore is off (`replacement`) are set in `data/realisticores/deposits/*.json` and can be changed by a datapack. An ore may also list `suppresses`: block ids of other mods' ores it suppresses besides its tags, for ores that carry no tags. A mineral may also give its own share for single zones (`fractions`), read by the laterite and the impact crater; prometheum uses it for the lush caves.
- Folders `config/realisticores/<deposit>/` from older versions are no longer read and can be deleted.
- **Pan looks.** An indicator in the deposit data may set `look`: `by` is `way` or `grade`, `sprites` names sprites in `textures/gui/sprites/pan/`. By way, the trail length is split into equal parts, one sprite each, the last one to the end of the trail. By grade, exactly four sprites: pale (under 5 g), barren, poor, rich. Without `look` the pan shows the item.

## Commands

`/locate realisticores <target>` finds the nearest deposit, like the vanilla locate command. Targets: `ophiolite`, `mafic_intrusion`, `kimberlite_pipe`, `hard_coal`, `lignite`, `anthracite`, `porphyry`, `bog_iron`, `iron_formation`, `granite_greisen`, `ore_veins`, `laterite` (a bauxite lens), `nickel_laterite` (a massif under a plateau), `evaporite_basin`, `salt_dome`, `emerald` (a vein in a folded evaporite basin), `salt_pan`, `beach_placer`, `impact_crater`, `ley_line` (a node). A deposit that is switched off is reported as not found.

## Compatibility

- **Ore suppression.** Enabling an ore removes the natural generation of every overworld ore with the same tag, from vanilla and from other mods. Enabling `coal` removes vanilla coal ore and anything else in `c:ores/coal`; enabling `uranium` removes other mods' uranium ores. Metal ores also suppress their metal: copper ores `c:ores/copper`, gossan gold and vein gold `c:ores/gold`, cinnabar `c:ores/redstone`, stibnite `c:ores/antimony`, galena `c:ores/lead`, silver `c:ores/silver`, bog iron, lake iron, laterite iron, siderite, hematite and magnetite `c:ores/iron`, bauxite `c:ores/aluminum`, nickel limonite, garnierite and pentlandite `c:ores/nickel`, asbolane and cobaltite `c:ores/cobalt`, chromitite `c:ores/chromite` and `c:ores/chromium`, platinum reef ore `c:ores/platinum`, `c:ores/iridium` and `mythicmetals:ores/platinum`, `/palladium` and `/osmium`, magnetitite `c:ores/vanadium`, wad, pyrolusite and braunite `c:ores/manganese`, cassiterite `c:ores/tin`, wolframite and scheelite `c:ores/tungsten`, sphalerite `c:ores/zinc`, zinnwaldite and lithium salt crust `c:ores/lithium`, marble lapis `c:ores/lapis`, rock salt and salt crust `c:ores/salt`, sylvite `c:ores/potassiumchloride`, native sulfur `c:ores/sulfur`, nitratine crust `c:ores/saltpeter` and `c:ores/niter`, calcite emerald `c:ores/emerald` (vanilla emerald ore then forms nowhere; villagers still trade emeralds), beach ilmenite `c:ores/ilmenite` and `c:ores/titanium`, zircon `c:ores/zircon`, monazite `c:ores/monazite`. Magnetite and chalcopyrite in skarn and chalcopyrite in the massive sulfide keep only their mineral tag, so they do not hold back iron or copper. The large vanilla iron and copper veins lose their ore and raw blocks as well. Other dimensions are left alone.
- **`suppressedOres`** in `main.toml` suppresses further ores, by block id or tag (`#c:ores/tin`).
- **`exemptMods`** in `main.toml` keeps mods out of the suppression by tag: their ore features and ore blocks generate as usual. Block ids listed in `suppressedOres` are still suppressed. Default: `alexscaves`, `spectrum`.
- **Ore generation of other kinds.** A feature that is no ore feature counts as one for every block its config places, given as a block state or a block id; blocks it only replaces or checks for do not count. A structure or feature nested in it is checked with it, so the whole feature goes once one part places a suppressed ore. This catches, for example, the ores of Immersive Engineering and the uranium patches and surface resource nodes of Oritech. Each feature suppressed this way is logged once, with the block that caused it.
- **`featureOres`** in `main.toml` names the ore block of ore generation whose config does not name it, as `feature=block`. Such a feature is suppressed whenever an ore feature placing that block would be. Default: empty.
- **Mythic Metals.** Twelve of its ores grow inside fitting deposits instead of its own ore veins: orichalcum in the peridotite of mafic intrusions and around the chromitite lenses of ophiolite massifs, adamantite in the deepest root of kimberlite pipes and in the shock zone under the breccia of impact craters, carmot in the calcite cap of salt domes and in the gypsum under salt pans, quadrillum in the taconite of iron formations, truesilver at the bottom of ore veins, richer with depth, aquarium among the lake ore on the bed of bog lakes, banglum in clinker and burning seams of coal fires, starrite in the melt glass of impact craters and as strewn ore in the topsoil downrange, unobtainium in the meteorite of large impact craters, beside quadrillum there, runite at the nodes of ley lines. Each has its own block and raw item with the `c:` and `mythicmetals:` tags of the Mythic ore (truesilver as `mythril` and `mithril`), so Mythic's own generation of these ores, and the mithril ore of Iron's Spellbooks, is suppressed like any other. Adamantite, truesilver and quadrillum also show as grains in the pan and settle into placers. Every one has an ore switch in its deposit section. Without Mythic Metals the deposits form as if these ores did not exist; truesilver also forms with Iron's Spellbooks alone. Morkite and prometheum grow like amethyst. Morkite budding blocks take 2 % of the hard coal and anthracite seams, never lignite, and sprout buds and clusters into neighbouring air or water source blocks at any depth; they burn like the seam where a coal fire reaches them. Prometheum root soil takes 3 % of the laterite soil under jungle and 5 % of the rooted dirt in lush caves, and grows a tuber downward into air while leaves, logs, saplings, vines or hanging roots stand within 32 blocks above it. Neither mother block drops anything, not even with silk touch, and pistons break them; only the cluster (two crystals, four with a cluster harvesting tool plus fortune) and the ripe tuber yield. Prometheum belongs to the laterite deposit, so switching the laterite off also removes it from the lush caves. Starrite also shows as dust in the pan downrange of a crater and settles into placers there. Raw unobtainium floats where it is dropped.
- **Forbidden Arcanus.** Stellarite ore grows in the central peak of large impact craters; mined without silk touch it explodes without breaking blocks and still drops raw stellarite; with silk touch it drops itself and stays quiet. Without the mod the peak is plain breccia. Runic stone and arcane crystal grow in ley lines.
- **Soulslike Weaponry.** Lunar ore and verglas crust grow in ley lines in place of its moonstone and verglas ores, which carry no tags and are suppressed by block id. Verglas crust melts to water like ice when broken without silk touch, and, broken in the Nether, leaves no water. Soulslike Weaponry alone already brings the ley lines, then with lunar ore and frost rifts only.
- **`oreBlockOverrides`** places another mod's block instead of this mod's ore while the ore is enabled, e.g. `peridot=othermod:peridot_ore`.
- **C2ME with Lithosphere.** Together they generate chunks at about half the speed, with or without this mod, because of C2ME's density function compiler. Set `useDensityFunctionCompiler = false` under `[vanillaWorldGenOptimizations]` in `config/c2me.toml`;
- **Tags.** Every resource carries the common `c:` tags (`c:ores/*`, `c:gems/*`, `c:raw_materials/*`, `c:storage_blocks/*`). Gems, ornamental stones and silver (natural diamond, peridot, pyrope, malachite, azurite, pyrite, tourmaline, tiger's eye, cassiterite, fluorite, topaz, sphalerite, raw silver) are armor trim materials; the other raw ores and the coals are not, as in vanilla.
- **JEI and EMI** show the recipes of the crystal press, the crucible, the shaft furnace and forging. JEI also shows, under Prospecting, which grains each deposit sheds and how far they travel, and, under Ore Deposits, the ores of each deposit with a cut-away picture and how it formed. Looking up the recipes of a rock, an ore or a raw material opens the deposits it is mined from. With JEIWorldGen or Just Enough Resources installed, their pages leave out the ores this mod suppresses. All of them are optional.
- **Creative tab.** One tab with a subtab per section: Prospecting, Smelting, Metals and one per deposit. The subtabs come from [Fractal](https://github.com/DaFuqs/Fractal), which ships inside the jar, so there is nothing extra to install.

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

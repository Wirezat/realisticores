# Ore veins

<img src="../.github/assets/ore_veins.png" alt="Ore veins">

Ore vein districts form in groups on hilly ground (terrain at the centre at least Y 75); some groups sit next to a porphyry copper deposit. A district is a swarm of 6 to 14 steep **quartz veins** of roughly one direction, 60 to 160 blocks long and 1 to 3 blocks thick on average. The veins swell and pinch, run through the stone into the deepslate and thin out at every end; their lower ends lie between Y -50 and -25. Near the surface they fan out into a web of fine veinlets. An **andesite cover** with a frayed edge lies over the district, **bleached andesite** follows the vein heads down to 30 blocks, and a white **sinter** terrace with a few shallow hot-spring pools marks the surface.

The ores follow the depth below the local ground, as heat did in the real veins:

| Zone | Depth below the ground | Ores in the vein quartz |
| --- | --- | --- |
| Top | 0 to 20 | cinnabar (redstone), stibnite |
| Boiling zone | 20 to 60 | gold, silver |
| Deep | below 60 | galena, sphalerite, a little silver |
| Surface | sinter, bleached andesite | cinnabar |

Most ore sits in steep **ore shoots** that cover about a third of a vein; between them the quartz is nearly barren. A third of the districts are barren in gold and silver, a third poor and a third rich; cinnabar, stibnite, galena and sphalerite are the same everywhere, so every district gives redstone.

Cinnabar ore drops redstone and glows when touched, like redstone ore. Silver counts as silver for other mods (`c:raw_materials/silver`), stibnite as antimony, galena as lead and sphalerite as zinc; how they become metal is listed under [Metals](metals.md). A stone pickaxe is enough for silver, galena and sphalerite. Raw silver is an armor trim material, and vein quartz is cut into a block of quartz in the stonecutter.

## Indicators

The ore vein map, a [survey map](../README.md#prospecting), marks a spot on the trail of a nearby district with a cross.

| Indicator | Travels about | Means |
| --- | --- | --- |
| Gold nugget | 300 blocks | a district is somewhere upstream |
| Redstone (cinnabar) | 100 blocks | getting closer |
| Galena | 60 blocks | the veins are near |

The shape of the gold in the pan shows the distance: angular grains within about 100 blocks of the district, rounded ones up to 200 blocks, flat flakes beyond. How rich the district is shows only in how much gold the pan holds.

## Placers

The gold settles in the same gold-bearing gravel and sand as the gold from porphyry copper. Richer districts feed richer placers.

| Placer | Washing gives |
| --- | --- |
| Gold-bearing Gravel, Gold-bearing Sand | 2 to 5 gold nuggets |
| Cinnabar-bearing Gravel, Cinnabar-bearing Sand | 1 to 3 redstone, rare, also below barren districts |

In `main.toml`, `abundance` sets how many groups of districts form per area, `size` the district radius, the spacing and the number and length of the veins. Vein width, dip and depth stay.

[Back to the README](../README.md)

# Evaporite basins

<img src="../.github/assets/evaporite.png" alt="Evaporite basins">

Where a sea or lake in a hot, dry climate loses more water than flows in, the brine thickens and its salts settle out one after the other: carbonate first, then gypsum and anhydrite, then rock salt, and last the potash salts. Salt is lighter than the rock above it and flows under load, so it rises in domes. Groundwater dissolves the top of a dome and leaves a cap rock of anhydrite, gypsum and calcite, where bacteria turn sulfate into native sulfur.

Basins lie under deserts and badlands (biome tag `realisticores:evaporite_biomes`, by default `#c:is_desert` and `#minecraft:is_badlands`), on a grid of 1180 blocks: a cell holds a basin if one of nine sample points in it is dry, centred on such a point. A basin is an ellipse about 300 to 750 blocks long. Basins in high mountains, with more than 100 blocks of relief inside, do not form.

The sequence lies flat, its top 30 to 45 blocks under the median ground of the basin, and thins out from 70 % of the radius to the rim. Under low ground it ends at least 30 blocks below the surface.

| Zone | Thickness at the centre | Rock | Ore |
| --- | --- | --- | --- |
| Potash | 1 to 2, only in the inner half | rock salt | 95 % sylvite ore |
| Salt | 6 to 12 | rock salt | rock salt itself |
| Sulfate | 2 to 4 | anhydrite | none |
| Carbonate | 1 to 2 | calcite | none |

## Salt domes

One to three domes per basin rise from the salt layer in its inner part, shaped like mushrooms: a stem of 70 % of the head width that widens in its top third to a head 30 to 60 blocks wide. The head stops 6 to 10 blocks under the surface, in streaks with 5 % sylvite ore. On top lies a cap rock 4 to 6 blocks thick: anhydrite in its lower half, then gypsum, then calcite with 95 % native sulfur ore. Where the cap rock comes within one block of the surface, gypsum shows through the soil in patches.

Three domes in ten in a dry spot have no cap rock: their salt reaches the surface as a salt glacier, replacing sand, dirt and sandstone. Outside dry biomes a dome always stays under its cap rock.

## Emeralds

A basin at the foot of mountains, with a point on its rim at least 30 blocks above its median ground, is folded: its sequence lies in folds 4 to 8 blocks high and 120 to 200 blocks apart, under 6 to 10 blocks of black shale. Four to eight faults cross it; along each runs a calcite vein 1 to 2 blocks wide through the black shale with 10 % calcite emerald ore, and a one-block halo of shale beside it with 5 % pyrite. Calcite emerald ore needs an iron pickaxe and drops emeralds like vanilla emerald ore.

## Finds and uses

Rock salt is a building stone that drops 1 to 4 salt (Fortune), with Silk Touch itself. Sylvite and native sulfur ore need any pickaxe and drop sylvite and 1 to 2 sulfur. Salt counts as `c:dusts/salt`, sulfur as `c:dusts/sulfur`, sylvite as `c:raw_materials/sylvite`.

`/locate realisticores evaporite_basin` finds a basin, `salt_dome` its nearest dome, `emerald` a vein in a folded basin. The evaporite map, a [survey map](../README.md#prospecting), draws a ring that holds a dome.

## Salt pans

<img src="../.github/assets/salt-pan.png" alt="Salt pans">

On flat dry lowland near sea level a salt crust forms where water collects and evaporates. A grid point every 16 blocks counts as pan lowland if it lies in a dry biome, at most 5 blocks above sea level and within 2 blocks of the ground 16 blocks away in each direction. Pans fill about half of such lowland in irregular patches.

A pan lies level: its floor is the lowest pan lowland within 32 blocks, never below sea level + 1. Ground above it is taken away, with its plants and snow; hollows below it are filled. Towards the edge the ground rises gently back to its own height over about two grid cells. The crust covers the inner part with a ragged edge: one block of salt crust over one to two blocks of gypsum, levelled sand on the bank around it.

Within 48 blocks of an ocean or beach the pan is a coastal sabkha with plain salt crust. Inland pans carry lithium salt crust and nitratine crust in small patches, 3 % each. All crusts are dug with a shovel: salt crust drops 1 to 2 salt, lithium crust lithium salt, nitratine crust nitratine. Lithium salt counts as `c:raw_materials/lithium`, nitratine as `c:dusts/saltpeter`.

`/locate realisticores salt_pan` finds the nearest crust. The salt pan map, a [survey map](../README.md#prospecting), draws a ring that holds one.

In `main.toml`, `abundance` sets how many evaporite basins form per area, `size` the basin radius and outline and the number of emerald faults; salt domes grow in number with the area, layer thicknesses stay. For salt pans, `abundance` sets the share of the flat dry lowland in pans, `size` the size of the pan patches; the share grows with the area.

[Back to the README](../README.md)

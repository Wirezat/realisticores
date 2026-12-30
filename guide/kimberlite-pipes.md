# Kimberlite pipes

<img src="../.github/assets/kimberlite.png" alt="Kimberlite pipes">

Pipes cluster in fields on old continental crust. Each pipe narrows with depth and changes facies from top to bottom: weathered kimberlite at the surface, volcaniclastic kimberlite and breccia in the crater, hypabyssal kimberlite and serpentinized kimberlite below, all wrapped in mantle peridotite.

| Ore | Zones | Share |
| --- | --- | --- |
| `diamond` | breccia, kimberlite, serpentinized, volcaniclastic, weathered | 0.00042, scaled by pipe grade |
| `bort` | same as diamond | 0.00021, scaled by pipe grade |
| `graphite` | breccia, kimberlite, serpentinized, peridotite | 0.004 |
| `peridot` | peridotite | 0.117 |

About half of all pipes are barren, a third poor, the rest rich. A natural diamond is its own item. It counts as a diamond everywhere (tags, beacon, anvil repair, villager trades), while the vanilla diamond becomes the *synthetic diamond* that comes out of the [crystal press](#crystal-press).

The soil over a pipe holds its weathered-out garnets: in patches, dirt and grass over the pipe turn to pyrope dirt and pyrope grass, speckled with dark red pyrope grains. Dug with a shovel, they sometimes give a pyrope.

Natural diamond, peridot and pyrope are armor trim materials.

## Indicators

The kimberlite map, a [survey map](../README.md#prospecting), marks a spot on the trail of a nearby field with a cross.

Kimberlite pipes shed **indicator minerals** that rivers and erosion carry away from the pipe. Each travels a different distance, so what you find tells you how close you are:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Pyrope garnet | 400 blocks | a pipe is somewhere upstream |
| Chromite | 300 blocks | getting closer |
| Ilmenite | 120 blocks | the pipe is near |
| Natural diamond | 150 blocks | rare, a diamond straight from the wash |

The colour of the pyrope also hints at the grade of the pipe it came from.

## Placers

Where the trail meets water or steep ground flattens, its heavy grains settle in gravel and sand.

| Placer | Washing gives |
| --- | --- |
| Ilmenite Gravel, Ilmenite Sand | 1 to 3 ilmenite |
| Pyrope Gravel, Pyrope Sand | 1 to 3 pyrope |
| Chromite Gravel, Chromite Sand | 1 to 3 chromite |
| Diamond-bearing Gravel, Diamond-bearing Sand | 1 natural diamond, rare |

In `main.toml`, `abundance` sets how many fields form per area, `size` the field radius, the spacing and diameter of the pipes. The number of pipes per field and their depth stay.

[Back to the README](../README.md)

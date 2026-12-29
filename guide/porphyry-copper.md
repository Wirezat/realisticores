# Porphyry copper

<img src="../.github/assets/porphyry.png" alt="Porphyry copper">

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

All copper ores count as copper for other mods (`c:ores/copper`) and smelt to a few copper nuggets, far more in the crucible and the shaft furnace, see [Metals](metals.md); gossan gold drops gold nuggets. While enabled, they suppress vanilla copper and gold ores.

Malachite, azurite, pyrite and tourmaline are armor trim materials.

## Indicators

The porphyry map, a [survey map](../README.md#prospecting), marks a spot on the trail of a nearby deposit with a cross.

Porphyry copper deposits sit on high ground, and streams wash their grains down into the valleys:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Tourmaline | 500 blocks | a deposit is somewhere upstream |
| Gold nugget | 250 blocks | getting closer |
| Chalcopyrite | 80 blocks | the deposit is near |

The shape of the gold in the pan shows the distance: angular grains within about 83 blocks of the deposit, rounded ones up to 167 blocks, flat flakes beyond.

## Placers

Where the trail meets water or steep ground flattens, its heavy grains settle in gravel and sand.

| Placer | Washing gives |
| --- | --- |
| Gold-bearing Gravel, Gold-bearing Sand | 2 to 5 gold nuggets |

In `main.toml`, `abundance` sets how many groups form per area, `size` the spacing in the group and the radius of the deposits, the radius at most 1.6 times; a deposit keeps its shape, so it also reaches deeper.

[Back to the README](../README.md)

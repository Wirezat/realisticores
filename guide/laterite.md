# Laterite

<img src="../.github/assets/laterite.png" alt="Laterite">

Under a warm, wet and dry climate, rain leaches silica, calcium and magnesium out of the rock over a long time and leaves aluminium and iron behind. Where the land is old and flat and drains well, a thick weathering profile grows: laterite. It is the only source of aluminium in this mod and the early source of nickel and cobalt.

Laterite forms on flat plateaus in savannas and jungles, from Y 76 up: within 8 blocks in each direction the ground rises or falls by at most 3 blocks. Slopes, valleys, rivers, beaches and water carry none. Towards the plateau edge every zone thins out over 12 blocks.

| Zone | Thickness | On common rock | Over an ophiolite massif |
| --- | --- | --- | --- |
| Soil | as found | red laterite dirt and laterite grass | same |
| Crust | 1 to 2 blocks, 1 to 2 blocks under the soil; closed on about 60 % of the plateau, broken up between | coarse dirt with 5 % laterite iron ore | same |
| Ore zone | 2 to 5 | mottled clay; in bauxite lenses nine tenths of it bauxite ore | nickel limonite ore with 22 % asbolane ore |
| Mottled zone | 2 to 4 | mottled clay | none |
| Saprolite | 3 to 6 | saprolite | serpentine saprolite with 8 % garnierite ore |

Bauxite lenses lie towards the plateau centre, a tenth of its area there, fewer towards the edge and none at the rim. Where the crust is broken up, the red soil lies right on the ore zone. On 15 % of the closed crust it reaches the surface as a bare red bench without grass.

The ground shows it: red laterite soil over the whole profile, bare crust, and loose limonite pieces on the soil, five times as many over broken crust as over closed crust.

All laterite ores are mined with any pickaxe; mottled clay, saprolite and the soils with a shovel. Laterite iron ore drops raw limonite, which becomes iron like bog iron. Raw nickel limonite gives a little nickel, garnierite three times as much, see [Metals](metals.md). Bauxite counts as aluminium (`c:raw_materials/aluminum`), nickel limonite and garnierite as nickel, asbolane as cobalt for other mods; their own recipes are listed under Metals too.

`/locate realisticores laterite` finds a bauxite lens, `nickel_laterite` a massif with at least 50 plateau columns above it. The laterite map, a [survey map](../README.md#prospecting), draws a ring that holds a bauxite lens.

## Ophiolite massifs

<img src="../.github/assets/ophiolite.png" alt="Ophiolite massifs">

Ophiolites are slivers of old ocean crust and mantle pushed onto the continents. Here they are lenses 60 to 150 blocks across and 30 to 60 blocks deep under the surface, flatter towards their frayed rim. Serpentinite forms the rim, the top and bands along joints; the core is peridotite. Later deposits cut through them like through common rock.

Massifs lie on a grid of 1500 blocks: a cell that reaches into a savanna or jungle holds one with a chance of a half, any other cell with a chance of an eighth. Nickel and cobalt form only where a massif lies under a laterite plateau. Half the soil over a massif is barren coarse dirt, and where the soil is only one block thick, serpentinite crops out. `/locate realisticores ophiolite` finds the nearest massif.

Three massifs in ten carry chromite: 1 to 4 lenses of chromitite in the peridotite core, 4 to 10 blocks long and 2 to 4 blocks thick, ore from end to end. Chromitite needs a stone pickaxe and drops chromite. The ophiolite map, a [survey map](../README.md#prospecting), marks a spot on the trail of one with a cross. Only these massifs shed grains:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Chromite | 400 blocks | a massif with lenses is somewhere upstream |
| Osmiridium | 200 blocks | rare; the massif is near |

Where the trail meets water or steep ground flattens, its heavy grains settle in gravel and sand.

| Placer | Washing gives |
| --- | --- |
| Chromite Gravel, Chromite Sand | 1 to 3 chromite |
| Osmiridium-bearing Gravel, Osmiridium-bearing Sand | 1 osmiridium, rare |

Osmiridium is the only source of osmium and iridium. Smelted or blasted it gives raw iridium; one osmiridium and one nitratine on the crafting table give raw osmium. Both recipes have a switch, `osmium` and `iridium` under `[deposits.ophiolite]` in `main.toml`; a recipe that is off is missing after the next `/reload`.

Switching the ophiolite off leaves the laterite as bauxite profile everywhere; switching the laterite off leaves the massifs with their barren soil. With `podiform_chromite` off the massifs form without lenses, shed no grains and feed no placers.

In `main.toml`, `abundance` below 1 leaves part of the plateaus without a profile; above 1 it has no effect, every fitting plateau already carries one. Laterite has no `size`: its extent is the plateau.

[Back to the README](../README.md)

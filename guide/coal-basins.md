# Coal basins

<img src="../.github/assets/coal.png" alt="Coal basins">

Basins come in three ranks: hard coal, lignite and anthracite. Seams fill whole layers between shale, mudstone and fireclay. Coaly soil and loose coal pieces mark where a seam comes up under the surface. The coal basin map, a [survey map](../README.md#prospecting), draws a ring that holds part of a rim, where the seams come up.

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
- **Ironstone.** Shale and mudstone hold flat nests of clay ironstone. On the topmost hard coal seam lies, in places, a one-block bed of blackband ironstone that drops raw siderite and sometimes coal. Where shale comes up under the soil it is rust-stained: dig there. Siderite counts as iron (`c:ores/iron`, `c:raw_materials/iron`); roasted, smelted in the shaft furnace and forged it becomes iron ingots, see [Metals](metals.md).
- **Seam fires and sal ammoniac.** Here and there a hard coal or lignite outcrop burns. The seam glows, smokes and hurts like magma, the rock above is baked to red clinker, and sal ammoniac crusts the clinker at the surface.

Sandstone, black shale and seam fires are part of every basin, whether or not their ores are switched on.

Rust-stained shale sometimes yields ochre when mined with a pickaxe.

In `main.toml`, `abundance` sets how many basins form per area, `size` the basin radius and outline and the number of faults. Seam thickness and depth stay.

[Back to the README](../README.md)

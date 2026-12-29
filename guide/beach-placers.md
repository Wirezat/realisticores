# Beach placers

<img src="../.github/assets/beach-placer.png" alt="Heavy mineral sand, block of zircon, block of monazite">

Surf and wind sort beach sand: light quartz is carried away, heavy grains stay behind. On some coasts they gather as dark layers of heavy mineral sand, the main source of titanium (ilmenite), zircon and monazite.

## Where

Only some coasts carry heavy mineral sand. About 30 % of the coast is a heavy mineral coast, in stretches some 3 km long; elsewhere a beach holds none. On such a coast, about half of the beach holds a lens: up to 200 blocks long along the shore, narrow across it.

The layers lie in the sand of `#realisticores:beach_placer_biomes` (beach and snowy beach) and of the dunes behind it, up to 32 blocks from the ocean, as long as a beach lies within 16 blocks. Distances come from the biomes, sampled every 4 blocks; rivers, lakes and stony shores do not count as coast. Only sand of `#realisticores:beach_placer_hosts` takes layers.

| Strip | Distance from the ocean | Layers |
|---|---|---|
| Swash | 0 to 8 | 1 to 3, the top one open where the beach lies at sea level |
| Beach | 9 to 16 | 1 to 2, the top one open in storm patches |
| Dune | 17 to 32 | 1 to 2, the top one 1 to 3 blocks down |

A layer is one block thick with one block of light sand between layers; more layers lie in the core of a lens than at its edge. Layers stop where the sand ends, so thin sand over stone holds fewer.

## Using it

Heavy mineral sand falls like sand and is dug with a shovel. Mined, it drops sand; with Silk Touch, itself. Washed with the pan it is always used up and gives one sand and 16 draws: ilmenite 60 %, zircon 38 %, monazite 2 %, else nothing. Each mineral has its own switch; a switched-off mineral leaves its share empty.

Zircon counts as `c:raw_materials/zircon`, monazite as `c:raw_materials/monazite`; ilmenite is the same item as from kimberlite placers.

While on, `beach_ilmenite` suppresses `c:ores/ilmenite` and `c:ores/titanium`, `zircon` suppresses `c:ores/zircon`, `monazite` suppresses `c:ores/monazite`.

`/locate realisticores beach_placer` finds the nearest beach with a lens, up to 8000 blocks away. The beach placer map, a [survey map](../README.md#prospecting), draws a ring that holds one.

In `main.toml`, `abundance` sets the share of the coast with heavy mineral sand, `size` the length of the lenses along the coast; the lens share grows with the area.

[Back to the README](../README.md)

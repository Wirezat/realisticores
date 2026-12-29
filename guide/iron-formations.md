# Iron formations

<img src="../.github/assets/iron_formation.png" alt="Iron formations">

Banded iron formations are layers of iron oxide and chert laid down in the early oceans, hundreds of metres thick and the largest iron source on Earth. Here they are rare and huge: a single tilted layer on the old cratons that also hold the kimberlite pipes, about one per 100 km². It meets the surface along a belt 600 to 1,200 blocks long and dips 5 to 15 degrees into the ground down to Y -50. Faults cut the layer and shift it up or down, so the outcrop jumps sideways.

| Part | Where | Rock | Ores |
| --- | --- | --- | --- |
| Rich cap | iron layer down to about 25 blocks below the ground | jaspilite | hematite in bands, tiger's eye |
| Taconite | iron layer deeper down | taconite | magnetite in bands, siderite |
| Manganese layer | in about a third of the formations, right above the iron | black shale | pyrolusite near the surface, braunite deeper |
| Footwall | below the iron | quartzite | none |
| Hanging wall | on top | black shale | pyrite |

Red earth and red grass stain the soil over the rich cap. Raw hematite from the cap and raw magnetite from the taconite go into the shaft furnace without roasting and give more iron than bog iron; magnetite takes twice as long, see [Metals](metals.md). Tiger's eye is an ornamental stone with its own armor trim colour. Hematite and magnetite count as iron for other mods (`c:raw_materials/iron`), pyrolusite and braunite as manganese (`c:raw_materials/manganese`), which the crucible smelts from them.

## Indicators

The iron formation map, a [survey map](../README.md#prospecting), marks a spot on the trail of a nearby formation with a cross.

Iron formations shed grains from every few hundred blocks of their belt:

| Indicator | Travels about | Means |
| --- | --- | --- |
| Raw magnetite | 800 blocks | a formation is somewhere upstream |
| Raw hematite | 400 blocks | getting closer |
| Pyrolusite | 90 blocks | the belt is near and carries manganese |

## Placers

Where the trail meets water or steep ground flattens, its heavy grains settle in gravel and sand.

| Placer | Washing gives |
| --- | --- |
| Magnetite Gravel, Magnetite Sand | 1 to 3 raw magnetite |

In `main.toml`, `abundance` sets how many belts form per area, `size` the length of a belt and the number of its faults. Layer thicknesses stay.

[Back to the README](../README.md)

# Mafic intrusions

<img src="../.github/assets/mafic.png" alt="Mafic intrusions">

A mafic intrusion is a large body of basalt melt that cooled slowly inside the crust. Heavy crystals sank while it cooled, so the rock is layered like a cake, and each layer holds its own ore. The Bushveld complex, the Great Dyke and Stillwater are the famous ones; they hold most of the world's chromium and platinum.

Intrusions lie on the old cratons that also hold the kimberlite pipes and the iron formations, never with their centre under an ocean. Each one is a shallow bowl, round or slightly oval, 100 to 200 blocks across and 13 to 25 blocks deep at its centre, under a low domed roof. The layers follow the floor of the bowl: they dip towards the centre and reach the surface as rings at the rim. In hills, part of the body sits inside the mountain and part of it is eroded away.

From the top down:

| Layer | Rock | Ores |
| --- | --- | --- |
| Upper zone | gabbro | two layers of magnetitite, each one block thick |
| Middle zone | norite | the platinum reef, one block thick, with platinum reef ore in nearly six blocks out of ten; a little pentlandite below the reef |
| Lower zone | peridotite | two layers of chromitite, each one block thick |
| Floor | massive pyrrhotite, at least one block | pentlandite 15 %, chalcopyrite 5 %, cobaltite 1 % |
| Below the floor | the rock around | five narrow chalcopyrite veins, up to 12 blocks deep |

Chromitite and magnetitite are layers made of ore from end to end.

| Ore | Drops | Use |
| --- | --- | --- |
| Chromitite | chromite | chromium (`c:raw_materials/chromite`), catalyst of the crystal press |
| Magnetitite | titanomagnetite | vanadium in the shaft furnace, or five iron nuggets in the blast furnace |
| Platinum Reef Ore | sperrylite | platinum (`c:raw_materials/platinum`) |
| Pentlandite Ore, Norite Pentlandite Ore | pentlandite | nickel |
| Cobaltite Ore | cobaltite | cobalt |
| Sulfide Chalcopyrite Ore | chalcopyrite | copper, like the chalcopyrite of the porphyries |

The platinum reef needs an iron pickaxe, everything else a stone pickaxe; gabbro and norite break with any pickaxe. How each ore becomes metal is listed under [Metals](metals.md).

## Finding one

The rim shows in the ground:

- **Rock ribs.** Over gabbro, norite and chromitite the rock breaks through the soil in patches along the rings.
- **Gossan.** Over the massive sulfide at the outer rim, half of the soil is rusty gossan or coarse dirt.
- **Loose pieces.** Chromitite pieces and magnetitite pieces lie on the ground up to 4 blocks beside their layer.

`/locate realisticores mafic_intrusion` finds the nearest intrusion.

## Indicators

The mafic intrusion map, a [survey map](../README.md#prospecting), marks a spot on the trail of a nearby intrusion with a cross.

| Indicator | Travels about | Means |
| --- | --- | --- |
| Chromite | 600 blocks | an intrusion is somewhere upstream |
| Native platinum | 200 blocks | rare; the intrusion is near |

Chromite alone also leads to a kimberlite pipe, where pyrope lies with it, or to an ophiolite massif with chromitite lenses. Native platinum gives platinum nuggets in the blast furnace, see [Metals](metals.md).

## Placers

Where the trail meets water or steep ground flattens, its heavy grains settle in gravel and sand.

| Placer | Washing gives |
| --- | --- |
| Chromite Gravel, Chromite Sand | 1 to 3 chromite |
| Platinum-bearing Gravel, Platinum-bearing Sand | 1 to 2 native platinum, rare |

## Switching off

With the deposit off there is no intrusion, no hint in the soil and no trail. A single ore that is off leaves the rock of its layer in its place, and its loose pieces go with it.

While enabled, the ores suppress other chromium, platinum, nickel, cobalt and vanadium ores; the platinum reef also holds back iridium ores and the platinum, palladium and osmium ores of Mythic Metals. Details in the [README](../README.md#compatibility).

In `main.toml`, `abundance` sets how many intrusions form per area, `size` the radius and outline and the number and length of the veins below the floor. Depth and layer thicknesses stay.

[Back to the README](../README.md)

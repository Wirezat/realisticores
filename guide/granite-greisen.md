# Granite greisen

<img src="../.github/assets/granite_greisen.png" alt="Granite greisen">

Granite domes form in groups on hilly ground (terrain at the centre at least Y 75). Each dome reaches from a frayed base around Y -40 up to its roof, the top of a cap of grey **greisen**: granite that hot fluids turned into quartz and mica. A swarm of steep **quartz veins** rises 20 to 60 blocks above the roof, roughly in one direction. The veins thin out at frayed ends and toward the dome rim, swell and pinch, and carry their ore in steep shoots. Erosion has cut the domes to different depths: slightly eroded ones show at most a few vein tips, moderately eroded ones show their veins, deeply eroded ones expose the greisen itself. The granite core is barren.

| Part | Rock | Ores |
| --- | --- | --- |
| Core | granite | none |
| Cap | greisen | cassiterite, wolframite, arsenopyrite, pyrite, fluorite, tourmaline, molybdenite, topaz, zinnwaldite |
| Veins | vein quartz | cassiterite, wolframite, arsenopyrite, fluorite, tourmaline; leaner than the cap but far larger, so most of the tin |
| Skarn lens, a fifth of the domes | skarn toward the dome, marble outside | skarn: cassiterite, scheelite, sphalerite, chalcopyrite, magnetite; marble: lapis lazuli in layers |

A third of the domes are barren (traces of tin), a third poor and a third rich in tin and tungsten. Cassiterite counts as tin for other mods (`c:raw_materials/tin`), wolframite and scheelite as tungsten, sphalerite as zinc and zinnwaldite as lithium; how they become metal is listed under [Metals](metals.md).

Cassiterite, fluorite, topaz and sphalerite are armor trim materials. Pyrite and flint make a pyrite striker, as in [bog iron](bog-iron.md).

## Indicators

The greisen map, a [survey map](../README.md#prospecting), marks a spot on the trail of a nearby dome with a cross.

| Indicator | Travels about | Means |
| --- | --- | --- |
| Cassiterite | 500 blocks | a dome is somewhere upstream |
| Topaz | 250 blocks | getting closer |
| Wolframite | 150 blocks | the dome is near |

The shape of the cassiterite in the pan shows the distance: angular grains within about 250 blocks of the dome, rounded ones further away. How rich the dome is shows only in how much cassiterite the pan holds.

## Placers

Where the trail meets water or steep ground flattens, its heavy grains settle in gravel and sand. Richer domes feed richer placers.

| Placer | Washing gives |
| --- | --- |
| Cassiterite Gravel, Cassiterite Sand | 1 to 3 cassiterite |
| Wolframite Gravel, Wolframite Sand | 1 to 2 wolframite, close to the dome |
| Topaz-bearing Gravel, Topaz-bearing Sand | 1 topaz, rare |

In `main.toml`, `abundance` sets how many groups of domes form per area, `size` the radius of dome and cap, the spacing in the group and the number and length of the veins. Cap thickness and vein width stay.

[Back to the README](../README.md)

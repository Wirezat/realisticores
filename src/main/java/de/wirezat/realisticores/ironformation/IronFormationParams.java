package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Settings of the iron formations.
 *
 * @param cellSize grid cell size in blocks; each cell holds at most one formation
 * @param chance chance that a cell holds a formation
 * @param jitter share of the cell the outcrop centre may move from the cell centre
 * @param length length of the outcrop belt along strike in blocks
 * @param dip dip of the layer in degrees
 * @param iron thickness of the iron layer in blocks, across the layer
 * @param manganeseChance chance that a formation carries a manganese layer
 * @param manganese thickness of the manganese layer in blocks
 * @param footwall thickness of the quartzite below the iron in blocks
 * @param hanging thickness of the black shale on top in blocks
 * @param capDepth depth below the ground down to which the layers are rich ore
 * @param capNoise amplitude of the noise on the cap depth in blocks
 * @param capWavelength size of the cap depth noise in blocks
 * @param pinchOutY Y about which the top of the iron layer has thinned out to nothing, frayed by a few blocks
 * @param pinchOutRamp height over which the layers thin out above that, as a multiple of the iron and footwall
 *     thickness
 * @param maxFaults most faults across a formation
 * @param faultThrow smallest and largest shift at a fault in blocks
 * @param anchorSamples terrain samples along the strike line that set the height of the layer
 * @param maxRelief largest height difference along the strike line; steeper cells hold no formation
 * @param taper share of the length at each end over which the layers thin out
 * @param soilShare share of the soil over the cap stained red, in patches
 * @param soilDepth deepest soil layer that is stained
 * @param soilWavelength size of the red soil patches in blocks
 * @param trailSpacing distance between the pan trail sources along the belt in blocks
 * @param plume indicator mineral trail settings
 */
public record IronFormationParams(int cellSize, double chance, double jitter, IntRange length, DoubleRange dip,
        IntRange iron, double manganeseChance, IntRange manganese, IntRange footwall, IntRange hanging, int capDepth,
        double capNoise, double capWavelength, int pinchOutY, double pinchOutRamp, int maxFaults,
        DoubleRange faultThrow, int anchorSamples, int maxRelief, double taper, double soilShare, int soilDepth,
        double soilWavelength, int trailSpacing, PlumeParams plume) {
    /**
     * Gives the default settings.
     *
     * @return the settings of the design
     */
    public static IronFormationParams defaults() {
        return new IronFormationParams(2120, 1.0, 0.3, new IntRange(600, 1200), new DoubleRange(5.0, 15.0),
                new IntRange(20, 40), 1.0 / 3.0, new IntRange(12, 24), new IntRange(8, 16), new IntRange(8, 16), 25,
                4.0, 24.0, -55, 1.5, 3, new DoubleRange(4.0, 10.0), 9, 40, 0.15, 0.4, 4, 16.0, 300,
                new PlumeParams(64.0, 1500.0, 0.8, 0.15, 20.0, 0.08, 2.5, 0.6, 0.5, 30.0,
                        PlumeParams.indicatorsOf(IronFormationDeposit.ID)));
    }
}

package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;

/**
 * Generation settings of the mafic intrusions.
 *
 * @param cells where intrusions lie
 * @param body size and shape of an intrusion
 * @param layers heights of the layers above the floor
 * @param veins chalcopyrite veins below the floor
 * @param surface hints in the soil above an intrusion
 * @param plume indicator mineral trail settings
 */
public record MaficParams(CellParams cells, BodyParams body, LayerParams layers, VeinParams veins,
        SurfaceParams surface, PlumeParams plume) {
    /**
     * The grid of intrusions.
     *
     * @param cellSize edge of a grid cell in blocks
     * @param chance chance of an intrusion in a cell on a craton
     * @param jitter largest offset of the centre from the cell centre, as a share of the cell
     */
    public record CellParams(int cellSize, double chance, double jitter) {
    }

    /**
     * The body.
     *
     * @param radius half of the long axis in blocks
     * @param minAspect smallest short axis as a share of the long axis
     * @param depthShare depth at the centre as a share of the radius
     * @param rimRise height of the rim above the rock surface as a share of the depth
     * @param soil blocks of soil assumed above the rock
     * @param roof height of the roof above the rim at the centre in blocks
     * @param anchorSamples terrain samples whose median sets the height
     * @param edgeNoise largest share by which the frayed outline narrows the radius
     * @param edgeWavelength size of the bulges of the outline in blocks
     * @param waviness largest shift of the layer boundaries in blocks
     * @param wavinessWavelength size of the waves of the layer boundaries in blocks
     */
    public record BodyParams(DoubleRange radius, double minAspect, double depthShare, double rimRise, int soil,
            double roof, int anchorSamples, double edgeNoise, double edgeWavelength, double waviness,
            double wavinessWavelength) {
    }

    /**
     * The layers; heights are shares of the body depth above the floor.
     *
     * @param sulfide top of the massive sulfide, at least one block thick
     * @param chromititeLow lower chromitite layer
     * @param chromititeHigh upper chromitite layer
     * @param peridotite top of the peridotite
     * @param reef platinum reef
     * @param norite top of the norite
     * @param magnetititeLow lower magnetitite layer
     * @param magnetititeHigh upper magnetitite layer
     * @param thickness thickness of the ore layers in blocks
     * @param reefWavelength size of the ore patches in the reef in blocks
     * @param disseminatedShare share of the norite below the reef that carries pentlandite
     */
    public record LayerParams(double sulfide, double chromititeLow, double chromititeHigh, double peridotite,
            double reef, double norite, double magnetititeLow, double magnetititeHigh, double thickness,
            double reefWavelength, double disseminatedShare) {
    }

    /**
     * The veins below the floor.
     *
     * @param count veins per intrusion
     * @param length length of a vein in blocks
     * @param depth deepest reach below the floor at the middle of a vein in blocks
     * @param halfWidth half of the thickness in blocks
     */
    public record VeinParams(int count, double length, double depth, double halfWidth) {
    }

    /**
     * Hints in the soil.
     *
     * @param ribShare share of the columns over gabbro, norite and chromitite where the rock breaks through the soil
     * @param gossanShare share of the columns over the massive sulfide with stained soil
     * @param gossanReach blocks above and below the sulfide that still count as over it
     * @param pieceShare share of the columns near an ore layer that carry loose pieces
     * @param pieceReach blocks from an ore layer up to which pieces lie
     */
    public record SurfaceParams(double ribShare, double gossanShare, int gossanReach, double pieceShare,
            int pieceReach) {
    }

    /**
     * Gives the start values of the design.
     *
     * @return default settings
     */
    public static MaficParams defaults() {
        return new MaficParams(new CellParams(3000, 0.5, 0.3),
                new BodyParams(new DoubleRange(50.0, 100.0), 0.8, 0.25, 0.1, 4, 10.0, 9, 0.1, 30.0, 0.5, 24.0),
                new LayerParams(0.08, 0.16, 0.30, 0.38, 0.46, 0.57, 0.65, 0.78, 1.0, 4.0, 0.02),
                new VeinParams(5, 30.0, 12.0, 0.7), new SurfaceParams(0.15, 0.5, 3, 0.1, 4),
                new PlumeParams(32.0, 1800.0, 0.6, 0.05, 20.0, 0.08, 2.5, 0.6, 0.5, 30.0,
                        PlumeParams.indicatorsOf(MaficIntrusion.ID)));
    }
}

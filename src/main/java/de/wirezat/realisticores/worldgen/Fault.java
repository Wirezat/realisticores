package de.wirezat.realisticores.worldgen;

/**
 * One vertical fault that shifts everything on its far side up or down.
 *
 * @param normalX X part of the unit normal
 * @param normalZ Z part of the unit normal
 * @param distance distance of the fault from the reference point in blocks
 * @param offset vertical shift of everything beyond the fault in blocks
 */
public record Fault(double normalX, double normalZ, double distance, double offset) {
    /**
     * Measures on which side of the fault a position lies.
     *
     * @param dx X of the position relative to the reference point
     * @param dz Z of the position relative to the reference point
     * @return signed distance in blocks, positive beyond the fault
     */
    public double side(double dx, double dz) {
        return dx * normalX + dz * normalZ - distance;
    }
}

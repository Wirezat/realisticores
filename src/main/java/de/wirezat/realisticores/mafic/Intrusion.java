package de.wirezat.realisticores.mafic;

/**
 * A mafic intrusion set into the terrain.
 *
 * @param site place and size
 * @param depth blocks from the rim down to the floor at the centre
 * @param rim Y at which floor and roof meet at the outline
 * @param cos cosine of the turn of the long axis
 * @param sin sine of the turn of the long axis
 */
public record Intrusion(Site site, double depth, double rim, double cos, double sin) {
    /**
     * Creates an intrusion, taking the turn of the long axis from the site.
     *
     * @param site place and size
     * @param depth blocks from the rim down to the floor at the centre
     * @param rim Y at which floor and roof meet at the outline
     */
    public Intrusion(Site site, double depth, double rim) {
        this(site, depth, rim, Math.cos(site.angle()), Math.sin(site.angle()));
    }

    /**
     * Gives the lowest point of the floor.
     *
     * @return Y of the floor at the centre
     */
    public double bottom() {
        return rim - depth;
    }
}

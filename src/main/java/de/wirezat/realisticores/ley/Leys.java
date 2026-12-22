package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.impact.Impacts;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Holds the shared ley line objects, rebuilt after a config change, and the overworld they lie in. */
public final class Leys {
    private static volatile LeyCarver carver;
    private static volatile TerrainProbe world;

    private Leys() {
    }

    /**
     * Gives the carver, building it from the config on first use.
     *
     * @return the carver
     */
    public static LeyCarver carver() {
        LeyCarver current = carver;
        if (current == null) {
            LeyParams params = LeyConfig.params();
            current = new LeyCarver(params, new LeyLines(Impacts.generator(), params), Impacts.carver(),
                    OreConfig.resolved().minerals(LeyLineDeposit.ID));
            carver = current;
        }
        return current;
    }

    /**
     * Tells whether a column of the overworld lies close enough to a ley line for its fantasy ores to be richer.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true near a line, false while no overworld is loaded or the craters or ley lines are switched off
     */
    public static boolean enriched(long seed, int x, int z) {
        TerrainProbe probe = world;
        return probe != null && OreConfig.resolved().active(ImpactCrater.ID) && carver().enriched(seed, x, z, probe);
    }

    /**
     * Remembers the overworld once it is loaded, before its first chunks generate.
     *
     * @param event the level load
     */
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            world = LevelTerrainProbe.of(level).orElse(null);
        }
    }

    /**
     * Forgets the overworld when the server stops.
     *
     * @param event the server stop
     */
    public static void onServerStopped(ServerStoppedEvent event) {
        world = null;
    }

    /** Drops the shared objects so the next use rebuilds them from the config. */
    public static void invalidate() {
        carver = null;
    }
}

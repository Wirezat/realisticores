package de.wirezat.realisticores.book;

import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.Surveys;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Finds the occurrence of a deposit a position belongs to. */
public final class Sites {
    public static final int REACH = 3000;

    private Sites() {
    }

    /**
     * Searches in the background; measuring new terrain can take seconds.
     *
     * @param level the world
     * @param depositId id of the deposit
     * @param x world X
     * @param z world Z
     * @return future of the occurrence, empty if none lies within {@link #REACH} blocks or the world has no deposits
     */
    public static CompletableFuture<Optional<Site>> at(ServerLevel level, String depositId, int x, int z) {
        Optional<TerrainProbe> probe = LevelTerrainProbe.of(level);
        Optional<DepositType> type = Deposits.ALL.stream().filter(deposit -> deposit.id().equals(depositId))
                .findFirst();
        if (level.dimension() != Level.OVERWORLD || probe.isEmpty() || type.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        long seed = level.getSeed();
        return CompletableFuture.supplyAsync(() -> type.get().site(seed, probe.get(), x, z), Surveys.mapExecutor());
    }
}

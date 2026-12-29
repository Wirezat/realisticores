package de.wirezat.realisticores.survey;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.coal.Coal;
import de.wirezat.realisticores.coal.CoalBasin;
import de.wirezat.realisticores.evaporite.EvaporiteBasin;
import de.wirezat.realisticores.greisen.GraniteGreisen;
import de.wirezat.realisticores.greisen.Greisen;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.impact.Impacts;
import de.wirezat.realisticores.indicator.Plume;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.indicator.TrailSource;
import de.wirezat.realisticores.ironformation.FormationGenerator;
import de.wirezat.realisticores.ironformation.IronFormation;
import de.wirezat.realisticores.ironformation.IronFormationDeposit;
import de.wirezat.realisticores.kimberlite.Kimberlite;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.kimberlite.Pipe;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.ley.Leys;
import de.wirezat.realisticores.mafic.MaficIntrusion;
import de.wirezat.realisticores.mafic.MaficIntrusions;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ophiolite.Ophiolites;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.porphyry.Porphyry;
import de.wirezat.realisticores.porphyry.PorphyryCopper;
import de.wirezat.realisticores.saltpan.SaltPan;
import de.wirezat.realisticores.veins.OreVeins;
import de.wirezat.realisticores.veins.Veins;
import de.wirezat.realisticores.worldgen.Surveys;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** The points the survey maps mark: a trail point for a cross, the centre of a search ring for a circle. */
public final class MapTargets {
    private static final int MAX_SEARCH = 40000;

    public static final TrailMapItem.Target KIMBERLITE = cross(KimberlitePipe.ID, MapTargets::kimberlite);
    public static final TrailMapItem.Target PORPHYRY = cross(PorphyryCopper.ID, trail(Porphyry::plumes));
    public static final TrailMapItem.Target IRON_FORMATION = cross(IronFormationDeposit.ID,
            MapTargets::ironFormation);
    public static final TrailMapItem.Target GREISEN = cross(GraniteGreisen.ID, trail(Greisen::plumes));
    public static final TrailMapItem.Target OPHIOLITE = cross(Ophiolite.ID, trail(Ophiolites::plumes));
    public static final TrailMapItem.Target MAFIC_INTRUSION = cross(MaficIntrusion.ID, trail(MaficIntrusions::plumes));
    public static final TrailMapItem.Target IMPACT_CRATER = cross(ImpactCrater.ID, trail(Impacts::plumes));
    public static final TrailMapItem.Target ORE_VEINS = cross(OreVeins.ID, trail(Veins::plumes));
    public static final TrailMapItem.Target BEACH_PLACER = ring(BeachPlacer.INSTANCE,
            search(BeachPlacer.INSTANCE, "beach_placer"));
    public static final TrailMapItem.Target COAL_BASIN = ring(CoalBasin.INSTANCE, (seed, probe, origin, limit) ->
            Coal.nearestRim(seed, probe, origin.getX(), origin.getZ(), limit,
                    RandomSource.create(origin.asLong())));
    public static final TrailMapItem.Target EVAPORITE_BASIN = ring(EvaporiteBasin.INSTANCE,
            search(EvaporiteBasin.INSTANCE, "salt_dome"));
    public static final TrailMapItem.Target LATERITE = ring(Laterite.INSTANCE,
            search(Laterite.INSTANCE, "laterite"));
    public static final TrailMapItem.Target LEY_LINE = ring(LeyLineDeposit.INSTANCE, (seed, probe, origin, limit) ->
            LeyLineDeposit.craters() ? Leys.carver().nearestLinePoint(seed, probe, origin.getX(), origin.getZ(),
                    limit) : Optional.empty());
    public static final TrailMapItem.Target SALT_PAN = ring(SaltPan.INSTANCE, search(SaltPan.INSTANCE, "salt_pan"));

    private MapTargets() {
    }

    /** Finds the marked point of one deposit kind on the background thread for surveys. */
    @FunctionalInterface
    interface TrailSearch {
        /**
         * Runs the search.
         *
         * @param seed world seed
         * @param probe reader for the original terrain
         * @param origin position of the player
         * @param random random numbers of this search alone
         * @return future of the point, empty if none was found
         */
        CompletableFuture<Optional<Plume.Spot>> find(long seed, TerrainProbe probe, BlockPos origin,
                RandomSource random);
    }

    /**
     * Creates a target that searches in the background while its deposit is switched on.
     *
     * @param depositId id of the deposit
     * @param search the search
     * @return the target
     */
    static TrailMapItem.Target cross(String depositId, TrailSearch search) {
        return (level, probe, player) -> {
            if (!OreConfig.resolved().active(depositId)) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            long seed = level.getSeed();
            BlockPos origin = player.blockPosition();
            RandomSource random = RandomSource.create(level.getRandom().nextLong());
            return CompletableFuture.supplyAsync(() -> search.find(seed, probe, origin, random), Surveys.executor())
                    .thenCompose(spot -> spot);
        };
    }

    /**
     * Creates a target that marks the centre of a ring around a found point.
     *
     * @param deposit the deposit
     * @param search finds the point the ring must hold
     * @return the target
     */
    static TrailMapItem.Target ring(DepositType deposit, LocateTarget.Search search) {
        return cross(deposit.id(), (seed, probe, origin, random) -> CompletableFuture.completedFuture(
                search.nearest(seed, probe, origin, MAX_SEARCH).map(pos -> SearchRing.centre(
                        new Plume.Spot(pos.getX(), pos.getZ()), random,
                        spot -> probe.land((int) Math.round(spot.x()), (int) Math.round(spot.z()))))));
    }

    /**
     * Gives a search of the locate command.
     *
     * @param deposit the deposit
     * @param name subcommand name of the search
     * @return the search
     * @throws java.util.NoSuchElementException if the deposit has no search of that name
     */
    static LocateTarget.Search search(DepositType deposit, String name) {
        return deposit.locateTargets().stream().filter(target -> target.name().equals(name)).findFirst()
                .orElseThrow().search();
    }

    /**
     * Creates a search for a trail point of the nearest deposit that has one.
     *
     * @param plumes gives the trails of the deposit kind
     * @param <S> kind of deposit
     * @return the search
     */
    private static <S extends TrailSource> TrailSearch trail(Supplier<Plumes<S>> plumes) {
        return (seed, probe, origin, random) -> plumes.get().mapSpotNear(seed, probe, probe.seaLevel(),
                origin.getX(), origin.getZ(), MAX_SEARCH, random.nextInt());
    }

    /**
     * Finds a trail point of the nearest kimberlite field, preferring trails of pipes with diamonds, else
     * of the nearest pipe that has one.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param origin position of the player
     * @param random random numbers of this search alone
     * @return future of the point, empty if no field lies within reach
     */
    private static CompletableFuture<Optional<Plume.Spot>> kimberlite(long seed, TerrainProbe probe, BlockPos origin,
            RandomSource random) {
        List<Pipe> pipes = new ArrayList<>(Kimberlite.generator()
                .nearestField(seed, origin.getX(), origin.getZ(), MAX_SEARCH)
                .map(field -> field.pipes()).orElse(List.of()));
        Util.shuffle(pipes, random);
        int pick = random.nextInt();
        return Kimberlite.mapSpot(seed, probe, probe.seaLevel(), pipes, pick)
                .thenCompose(spot -> spot.isPresent() ? CompletableFuture.completedFuture(spot)
                        : Kimberlite.plumes().mapSpotNear(seed, probe, probe.seaLevel(), origin.getX(), origin.getZ(),
                                MAX_SEARCH, pick));
    }

    /**
     * Finds a trail point of the nearest iron formation that has one, measuring formations one by one.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param origin position of the player
     * @param random random numbers of this search alone
     * @return future of the point, empty if no formation nearby has one
     */
    private static CompletableFuture<Optional<Plume.Spot>> ironFormation(long seed, TerrainProbe probe,
            BlockPos origin, RandomSource random) {
        FormationGenerator generator = IronFormation.generator();
        return IronFormation.plumes().firstMapSpot(seed, probe, probe.seaLevel(), Plumes.nearestFirst(
                generator::formationsNear, formation -> Math.hypot(formation.x() - origin.getX(),
                        formation.z() - origin.getZ()), IronFormation.params().cellSize(), seed, probe,
                origin.getX(), origin.getZ(), MAX_SEARCH)
                .flatMap(formation -> generator.knownTrailPoints(formation, probe).stream()), random.nextInt());
    }
}

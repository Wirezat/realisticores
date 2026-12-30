package de.wirezat.realisticores.book;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.advancement.DepositFinds;
import de.wirezat.realisticores.indicator.Measurement;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.worldgen.Surveys;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Writes what players wash and mine into their notes. */
public final class BookEvents {
    private static final double SAME_FIND = 32.0;
    private static final Set<Search> SEARCHES = ConcurrentHashMap.newKeySet();
    private static final Map<Search, List<BlockPos>> SEARCHED = new ConcurrentHashMap<>();

    /**
     * What a search for the occurrence of a find is about.
     *
     * @param player id of the player
     * @param deposit id of the deposit
     */
    private record Search(UUID player, String deposit) {
    }

    private BookEvents() {
    }

    /**
     * Notes a finished wash of plain sediment, one with grains once its occurrence is known.
     *
     * @param player the washing player
     * @param pos the washed block
     * @param result the measurement
     */
    public static void washed(ServerPlayer player, BlockPos pos, Measurement result) {
        if (player instanceof FakePlayer || player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        if (result.grains().isEmpty()) {
            change(player, notes -> notes.washedNothing(pos));
            return;
        }
        boolean traced = result.source() instanceof PlumePath<?>;
        int x = traced ? ((PlumePath<?>) result.source()).source().x() : pos.getX();
        int z = traced ? ((PlumePath<?>) result.source()).source().z() : pos.getZ();
        Wash wash = new Wash(pos, result.grains(), Optional.ofNullable(result.look()));
        sawGrains(player, result.grains().tenths().keySet());
        note(player, Sites.at(player.serverLevel(), result.deposit(), x, z),
                (notes, site) -> notes.washed(result.deposit(), site, wash));
    }

    /**
     * Notes grains that name no trail, as from a placer.
     *
     * @param player the washing player
     * @param ids indicator ids
     */
    public static void sawGrains(ServerPlayer player, Set<String> ids) {
        if (!(player instanceof FakePlayer)) {
            change(player, notes -> notes.sawGrains(ids));
        }
    }

    /**
     * Notes the ores of a block a player mined with a tool that harvests it, and the deposit it proves.
     *
     * @param event the block break event
     */
    public static void onBreak(BlockEvent.BreakEvent event) {
        BlockPos pos = event.getPos().immutable();
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer
                || !player.hasCorrectToolForDrops(event.getState(), player.level(), pos)) {
            return;
        }
        Set<String> ores = DepositFinds.ores(event.getState().getBlock());
        if (!player.getData(ModBook.NOTES).ores().containsAll(ores)) {
            change(player, notes -> notes.mined(ores));
        }
        DepositFinds.depositOf(event.getState().getBlock()).ifPresent(deposit -> found(player, deposit, pos));
    }

    /**
     * Gives a player the book on their first login, unless the config switches the gift off.
     *
     * @param event the login event
     */
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && OreConfig.BOOK_GIFT.get()
                && !player.getData(ModBook.NOTES).gifted()) {
            ItemStack book = ModItems.FIELD_BOOK.toStack();
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
            change(player, FieldNotes::withGift);
        }
    }

    /**
     * Forgets the searched places of a player who leaves.
     *
     * @param event the logout event
     */
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SEARCHED.keySet().removeIf(search -> search.player().equals(event.getEntity().getUUID()));
    }

    /**
     * Uncovers the glued maps while a player holds the book in the overworld.
     *
     * @param event the player tick
     */
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Level.OVERWORLD
                && player.isHolding(ModItems.FIELD_BOOK.get())) {
            MapPasting.reveal(player);
        }
    }

    /**
     * Notes a find once its occurrence is known, unless one of the same deposit close by is noted or was searched, or
     * a search is running.
     *
     * @param player the player
     * @param deposit id of the deposit
     * @param pos the mined block
     */
    private static void found(ServerPlayer player, String deposit, BlockPos pos) {
        boolean known = player.getData(ModBook.NOTES).pages().stream().filter(page -> page.deposit().equals(deposit))
                .flatMap(page -> page.finds().stream()).anyMatch(find -> close(find.pos(), pos));
        Search search = new Search(player.getUUID(), deposit);
        if (!known && SEARCHED.getOrDefault(search, List.of()).stream().noneMatch(done -> close(done, pos))
                && SEARCHES.add(search)) {
            note(player, Sites.at(player.serverLevel(), deposit, pos.getX(), pos.getZ())
                            .whenComplete((site, failure) -> SEARCHES.remove(search)),
                    (notes, site) -> {
                        SEARCHED.computeIfAbsent(search, key -> new ArrayList<>()).add(pos);
                        return notes.found(deposit, site, pos);
                    });
        }
    }

    private static boolean close(BlockPos first, BlockPos second) {
        return Math.hypot(first.getX() - second.getX(), first.getZ() - second.getZ()) < SAME_FIND;
    }

    /**
     * Changes the notes on the server thread once an occurrence is known, unless the player is gone by then.
     *
     * @param player the player
     * @param site future of the occurrence
     * @param change gives the changed notes for the occurrence
     */
    private static void note(ServerPlayer player, CompletableFuture<Optional<Site>> site,
            BiFunction<FieldNotes, Site, FieldNotes> change) {
        site.thenAcceptAsync(found -> {
            if (player.server.isSameThread() && !player.isRemoved()) {
                found.ifPresent(at -> change(player, notes -> change.apply(notes, at)));
            }
        }, player.server).whenComplete(Surveys::logFailure);
    }

    /**
     * Changes the notes of a player.
     *
     * @param player the player
     * @param change gives the changed notes
     */
    private static void change(ServerPlayer player, UnaryOperator<FieldNotes> change) {
        player.setData(ModBook.NOTES, change.apply(player.getData(ModBook.NOTES)));
    }
}

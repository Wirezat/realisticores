package de.wirezat.realisticores.book;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.IndicatorSource;
import de.wirezat.realisticores.indicator.Measurement;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.survey.SurveyMaps;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.Surveys;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

/** Glues maps into the field book, uncovers them and sends them to the reader. */
public final class MapPasting {
    private static final int HALF_MAP = 64;
    private static final int SIGHT = 128;
    private static final String CROSS = "+";
    private static final String RING = "ring";
    private static final Set<UUID> PASTING = ConcurrentHashMap.newKeySet();

    /** What happens to a map that is glued into the book. */
    public enum Verdict {
        PASTE,
        REPLACE,
        FINDS_PAGE,
        OPEN_PLACE,
        HAS_SURVEY,
        NOT_COVERED,
        NOT_OVERWORLD
    }

    private MapPasting() {
    }

    /**
     * Judges whether a map can be glued onto a page.
     *
     * @param map data of the map
     * @param survey true for a survey map
     * @param marks washes and finds of the page, null without an open page
     * @param hasMap whether a map is glued onto the page
     * @param surveyed whether that map is a survey map
     * @return what happens to the map
     */
    public static Verdict judge(MapItemSavedData map, boolean survey, @Nullable List<BlockPos> marks, boolean hasMap,
            boolean surveyed) {
        if (map.dimension != Level.OVERWORLD) {
            return Verdict.NOT_OVERWORLD;
        }
        if (survey) {
            return Verdict.FINDS_PAGE;
        }
        if (marks == null) {
            return Verdict.OPEN_PLACE;
        }
        if (surveyed) {
            return Verdict.HAS_SURVEY;
        }
        if (marks.stream().noneMatch(pos -> near(map.centerX, map.centerZ, map.scale, pos.getX(), pos.getZ(), 0))) {
            return Verdict.NOT_COVERED;
        }
        return hasMap ? Verdict.REPLACE : Verdict.PASTE;
    }

    /**
     * Judges every filled map a player carries.
     *
     * @param player the player
     * @param page number of the open page, 0 without one
     * @return verdicts by inventory slot
     */
    public static Map<Integer, Verdict> judgeAll(ServerPlayer player, int page) {
        Map<Integer, Verdict> verdicts = new HashMap<>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            MapItemSavedData data = data(stack, player.level());
            if (data != null) {
                verdicts.put(slot, judge(stack, data, player.getData(ModBook.NOTES).page(page)));
            }
        }
        return verdicts;
    }

    private static Verdict judge(ItemStack stack, MapItemSavedData data, Optional<Page> page) {
        List<BlockPos> marks = page.map(open -> Stream.concat(open.washes().stream().map(Wash::pos),
                open.finds().stream().map(Find::pos)).toList()).orElse(null);
        return judge(data, surveyedDeposit(stack).isPresent(), marks, page.flatMap(Page::map).isPresent(),
                page.filter(Page::surveyed).isPresent());
    }

    /**
     * Finds the deposit a filled survey map was made for.
     *
     * @param map the map
     * @return deposit id, empty for any other map
     */
    public static Optional<String> surveyedDeposit(ItemStack map) {
        Component name = map.get(DataComponents.ITEM_NAME);
        if (name == null || !(name.getContents() instanceof TranslatableContents contents)) {
            return Optional.empty();
        }
        return SurveyMaps.ALL.stream()
                .filter(entry -> contents.getKey().equals(entry.item().get().getDescriptionId() + ".filled"))
                .map(SurveyMaps.Entry::depositId).findFirst();
    }

    /**
     * Reads the mark of a survey map.
     *
     * @param map the map
     * @param data data of the map
     * @return the cross, or the ring around the middle of its dots, without dots around the map centre
     */
    public static PastedMap.Mark mark(ItemStack map, MapItemSavedData data) {
        Map<String, MapDecorations.Entry> decorations =
                map.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY).decorations();
        MapDecorations.Entry cross = decorations.get(CROSS);
        if (cross != null) {
            return new PastedMap.Mark(false, (int) cross.x(), (int) cross.z());
        }
        List<MapDecorations.Entry> dots = decorations.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(RING)).map(Map.Entry::getValue).toList();
        return new PastedMap.Mark(true,
                (int) Math.round(dots.stream().mapToDouble(MapDecorations.Entry::x).average().orElse(data.centerX)),
                (int) Math.round(dots.stream().mapToDouble(MapDecorations.Entry::z).average().orElse(data.centerZ)));
    }

    /**
     * Glues a map of a player into the book: a survey map onto the page of its deposit, any other onto an open page.
     *
     * @param player the player
     * @param slot inventory slot of the map
     * @param page number of the open page, 0 without one
     */
    public static void paste(ServerPlayer player, int slot, int page) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        MapItemSavedData data = data(stack, player.level());
        if (data == null) {
            return;
        }
        switch (judge(stack, data, player.getData(ModBook.NOTES).page(page))) {
            case PASTE, REPLACE -> glue(player, stack, page, PastedMap.of(stack, data, Optional.empty()));
            case FINDS_PAGE -> pasteSurvey(player, slot, surveyedDeposit(stack).orElseThrow(),
                    PastedMap.of(stack, data, Optional.of(mark(stack, data))));
            default -> {
            }
        }
    }

    /**
     * Glues a survey map onto the page of the occurrence it marks once that is known, if the map is still there. Does
     * nothing while another survey map of the player is being glued.
     *
     * @param player the player
     * @param slot inventory slot of the map
     * @param deposit id of the deposit of the map
     * @param map the map with its mark
     */
    private static void pasteSurvey(ServerPlayer player, int slot, String deposit, PastedMap map) {
        if (!PASTING.add(player.getUUID())) {
            return;
        }
        PastedMap.Mark mark = map.mark().orElseThrow();
        markedSite(player.serverLevel(), deposit, mark).whenComplete(
                (site, failure) -> PASTING.remove(player.getUUID())).thenAcceptAsync(site -> {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!player.server.isSameThread() || player.isRemoved()
                    || !stack.is(Items.FILLED_MAP) || !map.id().equals(stack.get(DataComponents.MAP_ID))) {
                return;
            }
            if (site.isEmpty()) {
                player.displayClientMessage(Component.translatable("book.realisticores.map.no_place"), false);
                return;
            }
            FieldNotes notes = player.getData(ModBook.NOTES).withPage(deposit, site.get());
            Page page = notes.pageOf(deposit, site.get()).orElseThrow();
            if (page.surveyed()) {
                player.displayClientMessage(Component.translatable("book.realisticores.map.has_survey"), false);
                return;
            }
            player.setData(ModBook.NOTES, notes);
            glue(player, stack, page.number(), map);
        }, player.server).whenComplete(Surveys::logFailure);
    }

    /**
     * Finds the occurrence a survey map marks: the head of the trail at a cross, else what lies at the mark.
     *
     * @param level the overworld
     * @param deposit id of the deposit
     * @param mark the mark
     * @return future of the occurrence, empty if there is none
     */
    private static CompletableFuture<Optional<Site>> markedSite(ServerLevel level, String deposit,
            PastedMap.Mark mark) {
        Optional<IndicatorSource> indicators = Deposits.ALL.stream().filter(type -> type.id().equals(deposit))
                .findFirst().flatMap(DepositType::indicators);
        CompletableFuture<Measurement> trail = mark.ring() || indicators.isEmpty()
                || !OreConfig.resolved().active(deposit) || level.dimension() != Level.OVERWORLD
                ? CompletableFuture.completedFuture(Measurement.NONE)
                : LevelTerrainProbe.of(level).map(probe -> indicators.get().measure(level, probe,
                        new BlockPos(mark.x(), level.getSeaLevel(), mark.z())))
                        .orElse(CompletableFuture.completedFuture(Measurement.NONE));
        return trail.thenCompose(found -> found.source() instanceof PlumePath<?> path
                ? Sites.at(level, deposit, path.source().x(), path.source().z())
                : Sites.at(level, deposit, mark.x(), mark.z()));
    }

    /**
     * Takes one map from a stack, notes it on a page and gives back the map it replaces.
     *
     * @param player the player
     * @param stack the stack of the map
     * @param page number of the page
     * @param map the map to note
     */
    private static void glue(ServerPlayer player, ItemStack stack, int page, PastedMap map) {
        FieldNotes notes = player.getData(ModBook.NOTES);
        Optional<PastedMap> old = notes.page(page).flatMap(Page::map);
        stack.shrink(1);
        player.setData(ModBook.NOTES, notes.pasted(page, map));
        old.map(PastedMap::toStack).ifPresent(replaced -> {
            if (!player.getInventory().add(replaced)) {
                player.drop(replaced, false);
            }
        });
        BookPayload.send(player, false);
    }

    /**
     * Uncovers the glued maps around a player as if they held them.
     *
     * @param player a player in the overworld with the book in hand
     */
    public static void reveal(ServerPlayer player) {
        for (Page page : player.getData(ModBook.NOTES).pages()) {
            page.map().filter(map -> near(map.x(), map.z(), map.scale(), player.getX(), player.getZ(), SIGHT))
                    .map(map -> player.level().getMapData(map.id())).filter(data -> !data.locked)
                    .ifPresent(data -> ((MapItem) Items.FILLED_MAP).update(player.level(), player, data));
        }
    }

    /**
     * Sends a player the pictures of the glued maps.
     *
     * @param player the player
     * @param notes the notes of the player
     */
    public static void send(ServerPlayer player, FieldNotes notes) {
        for (Page page : notes.pages()) {
            MapId id = page.map().map(PastedMap::id).orElse(null);
            MapItemSavedData data = MapItem.getSavedData(id, player.level());
            if (data != null) {
                player.connection.send(new ClientboundMapItemDataPacket(id, data.scale, data.locked, null,
                        new MapItemSavedData.MapPatch(0, 0, MapItem.IMAGE_WIDTH, MapItem.IMAGE_HEIGHT,
                                data.colors.clone())));
            }
        }
    }

    /**
     * Reads the data of a filled map.
     *
     * @param stack any stack
     * @param level the world
     * @return the data, null if the stack is no map with data
     */
    private static @Nullable MapItemSavedData data(ItemStack stack, Level level) {
        return stack.is(Items.FILLED_MAP) ? MapItem.getSavedData(stack.get(DataComponents.MAP_ID), level) : null;
    }

    /**
     * Tells whether a position lies on a map or close to it.
     *
     * @param centerX world X of the map centre
     * @param centerZ world Z of the map centre
     * @param scale map scale, the power of two of the blocks per pixel
     * @param x world X
     * @param z world Z
     * @param margin how far outside the map still counts, in blocks
     * @return true on the map or within the margin
     */
    private static boolean near(int centerX, int centerZ, int scale, double x, double z, int margin) {
        int reach = (HALF_MAP << scale) + margin;
        return Math.abs(x - centerX) <= reach && Math.abs(z - centerZ) <= reach;
    }
}

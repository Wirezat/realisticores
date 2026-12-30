package de.wirezat.realisticores.book;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.Deposit;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * What the field book shows one player: only what they know.
 *
 * @param pages the pages of the occurrences
 * @param blanks washes without grains
 * @param ores ids of the ores the player mined
 * @param grains ids of the indicators the player washed
 * @param found ids of the deposits the player found
 * @param hinted ids of the deposits the player holds evidence of
 * @param visibility what can be found in this world, together with everything the player already found
 */
public record BookView(List<PageView> pages, List<BlockPos> blanks, Set<String> ores, Set<String> grains,
        Set<String> found, Set<String> hinted, Visibility visibility) {
    public static final StreamCodec<ByteBuf, BookView> STREAM_CODEC = NeoForgeStreamCodecs.composite(
            PageView.STREAM_CODEC.apply(ByteBufCodecs.list()), BookView::pages,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), BookView::blanks,
            Visibility.IDS, BookView::ores, Visibility.IDS, BookView::grains, Visibility.IDS, BookView::found,
            Visibility.IDS, BookView::hinted, Visibility.STREAM_CODEC, BookView::visibility, BookView::new);

    /**
     * One page as the player sees it.
     *
     * @param number number of the page
     * @param deposit id of the deposit, empty while the player cannot know it
     * @param washes washes of the occurrence
     * @param finds blocks the player mined there
     * @param map the map glued onto the page
     */
    public record PageView(int number, String deposit, List<Wash> washes, List<BlockPos> finds,
            Optional<PastedMap> map) {
        public static final StreamCodec<ByteBuf, PageView> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, PageView::number, ByteBufCodecs.STRING_UTF8, PageView::deposit,
                Wash.STREAM_CODEC.apply(ByteBufCodecs.list()), PageView::washes,
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), PageView::finds,
                ByteBufCodecs.optional(PastedMap.STREAM_CODEC), PageView::map, PageView::new);
    }

    /**
     * Picks what a player may see.
     *
     * @param notes the notes of the player
     * @param visibility what can be found in this world
     * @return the view
     */
    public static BookView of(FieldNotes notes, Visibility visibility) {
        Knowledge knowledge = new Knowledge(notes, visibility);
        List<PageView> pages = notes.pages().stream().map(page -> new PageView(page.number(),
                knowledge.home(page).orElse(""), page.washes(), page.finds().stream().map(Find::pos).toList(),
                page.map())).toList();
        Set<String> found = deposits(notes, knowledge::found);
        return new BookView(pages, notes.blanks(), notes.ores(), notes.grains(), found,
                deposits(notes, knowledge::hinted), withFinds(visibility,
                pages.stream().map(PageView::deposit).filter(id -> !id.isEmpty()).toList(), notes.ores()));
    }

    /**
     * Lists the deposits of the pages that match a rule.
     *
     * @param notes the notes
     * @param rule tells whether a deposit counts, by id
     * @return deposit ids
     */
    private static Set<String> deposits(FieldNotes notes, Predicate<String> rule) {
        return notes.pages().stream().map(Page::deposit).distinct().filter(rule)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Adds what the player already has notes about to what can be found.
     *
     * @param visibility what can be found in this world
     * @param known ids of the deposits the player has pages about
     * @param mined ids of the mined ores
     * @return the visibility with all of them, an ore no deposit places any more under its shipped deposit
     */
    private static Visibility withFinds(Visibility visibility, List<String> known, Set<String> mined) {
        Set<String> deposits = new HashSet<>(visibility.deposits());
        deposits.addAll(known);
        Map<String, Set<String>> ores = new HashMap<>(visibility.ores());
        mined.stream().filter(ore -> !visibility.ore(ore)).forEach(ore -> shippedIn(ore).ifPresent(deposit -> {
            Set<String> placed = new HashSet<>(ores.getOrDefault(deposit, Set.of()));
            placed.add(ore);
            ores.put(deposit, Set.copyOf(placed));
        }));
        return new Visibility(Set.copyOf(deposits), Map.copyOf(ores), visibility.grains());
    }

    /**
     * Finds the first deposit that carries an ore in the shipped data.
     *
     * @param ore ore id
     * @return deposit id, empty for an ore the mod no longer has
     */
    private static Optional<String> shippedIn(String ore) {
        return OreConfig.registry().deposits().values().stream()
                .filter(deposit -> deposit.minerals().stream().anyMatch(mineral -> mineral.ore().equals(ore)))
                .map(Deposit::id).findFirst();
    }
}

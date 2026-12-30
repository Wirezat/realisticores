package de.wirezat.realisticores.book;

import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

/**
 * What one player noted in the field; every change gives new notes. Ids stay plain names, known to the mod or not.
 *
 * @param pages one page per occurrence, in the order they were opened
 * @param blanks the last washes without grains, oldest first
 * @param ores ids of the ores the player mined
 * @param grains ids of the indicators the player washed
 * @param gifted true once the player was given the book
 */
public record FieldNotes(List<Page> pages, List<BlockPos> blanks, Set<String> ores, Set<String> grains,
        boolean gifted) {
    public static final FieldNotes EMPTY = new FieldNotes(List.of(), List.of(), Set.of(), Set.of(), false);
    public static final int MAX_BLANKS = 256;
    public static final int LOOSE_DISTANCE = 256;
    public static final Codec<FieldNotes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Page.CODEC.listOf().fieldOf("pages").forGetter(FieldNotes::pages),
            BlockPos.CODEC.listOf().fieldOf("blanks").forGetter(FieldNotes::blanks),
            NeoForgeExtraCodecs.setOf(Codec.STRING).fieldOf("ores").forGetter(FieldNotes::ores),
            NeoForgeExtraCodecs.setOf(Codec.STRING).fieldOf("grains").forGetter(FieldNotes::grains),
            Codec.BOOL.fieldOf("gifted").forGetter(FieldNotes::gifted)).apply(instance, FieldNotes::new));

    /**
     * Notes a wash with grains on the page of its occurrence.
     *
     * @param deposit id of the deposit the grains come from
     * @param site the occurrence
     * @param wash the wash
     * @return the changed notes
     */
    public FieldNotes washed(String deposit, Site site, Wash wash) {
        return changed(deposit, site, page -> page.with(wash)).sawGrains(wash.grains().tenths().keySet());
    }

    /**
     * Notes a wash without grains and forgets the oldest ones beyond {@link #MAX_BLANKS}.
     *
     * @param pos the washed block
     * @return the changed notes
     */
    public FieldNotes washedNothing(BlockPos pos) {
        List<BlockPos> changed = new ArrayList<>(blanks);
        changed.remove(pos);
        changed.add(pos);
        return new FieldNotes(pages,
                List.copyOf(changed.subList(Math.max(0, changed.size() - MAX_BLANKS), changed.size())), ores, grains,
                gifted);
    }

    /**
     * Notes grains without a trail, as from a placer.
     *
     * @param ids indicator ids
     * @return the changed notes
     */
    public FieldNotes sawGrains(Set<String> ids) {
        return new FieldNotes(pages, blanks, ores, Set.copyOf(Sets.union(grains, ids)), gifted);
    }

    /**
     * Notes mined ores.
     *
     * @param ids ore ids
     * @return the changed notes
     */
    public FieldNotes mined(Set<String> ids) {
        return new FieldNotes(pages, blanks, Set.copyOf(Sets.union(ores, ids)), grains, gifted);
    }

    /**
     * Notes a mined block that proves a deposit on the page of its occurrence.
     *
     * @param deposit id of the deposit
     * @param site the occurrence
     * @param pos the mined block
     * @return the changed notes
     */
    public FieldNotes found(String deposit, Site site, BlockPos pos) {
        return changed(deposit, site, page -> page.with(site, pos));
    }

    /**
     * Glues a map onto a page.
     *
     * @param number number of the page
     * @param map the map
     * @return the changed notes, unchanged without such a page
     */
    public FieldNotes pasted(int number, PastedMap map) {
        return withPages(pages.stream().map(page -> page.number() == number ? page.with(map) : page).toList());
    }

    /**
     * Opens a page for an occurrence unless it has one.
     *
     * @param deposit id of the deposit
     * @param site the occurrence
     * @return notes with a page of the occurrence
     */
    public FieldNotes withPage(String deposit, Site site) {
        if (pageOf(deposit, site).isPresent()) {
            return this;
        }
        int number = pages.stream().mapToInt(Page::number).max().orElse(0) + 1;
        List<Page> changed = new ArrayList<>(pages);
        changed.add(new Page(number, deposit, site.x(), site.z(), List.of(), List.of(), Optional.empty()));
        return withPages(List.copyOf(changed));
    }

    /**
     * Notes that the player was given the book.
     *
     * @return the changed notes
     */
    public FieldNotes withGift() {
        return new FieldNotes(pages, blanks, ores, grains, true);
    }

    /**
     * Finds a page by its number.
     *
     * @param number number of the page
     * @return the page, empty without such a page
     */
    public Optional<Page> page(int number) {
        return pages.stream().filter(page -> page.number() == number).findFirst();
    }

    /**
     * Finds the page of an occurrence.
     *
     * @param deposit id of the deposit
     * @param site the occurrence
     * @return the page with the same centre, for a loose site the nearest one within {@link #LOOSE_DISTANCE}
     */
    public Optional<Page> pageOf(String deposit, Site site) {
        int limit = site.loose() ? LOOSE_DISTANCE : 0;
        return pages.stream().filter(page -> page.deposit().equals(deposit) && distance(page, site) <= limit)
                .min(Comparator.comparingDouble(page -> distance(page, site)));
    }

    /**
     * Measures how far a page lies from an occurrence.
     *
     * @param page the page
     * @param site the occurrence
     * @return distance of the centres in blocks
     */
    private static double distance(Page page, Site site) {
        return Math.hypot(page.siteX() - site.x(), page.siteZ() - site.z());
    }

    /**
     * Changes the page of an occurrence, opening it first if needed.
     *
     * @param deposit id of the deposit
     * @param site the occurrence
     * @param change gives the changed page
     * @return the changed notes
     */
    private FieldNotes changed(String deposit, Site site, UnaryOperator<Page> change) {
        FieldNotes opened = withPage(deposit, site);
        int number = opened.pageOf(deposit, site).orElseThrow().number();
        return opened.withPages(opened.pages.stream()
                .map(page -> page.number() == number ? change.apply(page) : page).toList());
    }

    /**
     * Replaces all pages.
     *
     * @param changed the new pages
     * @return the changed notes
     */
    private FieldNotes withPages(List<Page> changed) {
        return new FieldNotes(changed, blanks, ores, grains, gifted);
    }
}

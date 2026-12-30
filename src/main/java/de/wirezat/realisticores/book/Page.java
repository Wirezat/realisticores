package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;

/**
 * Everything a player noted about one occurrence of a deposit.
 *
 * @param number number of the page, starting at 1
 * @param deposit id of the deposit
 * @param siteX world X of the occurrence, see {@link Site#x}
 * @param siteZ world Z of the occurrence
 * @param washes washes with grains of the occurrence, oldest first
 * @param finds one find per found part, oldest first
 * @param map the map glued onto the page
 */
public record Page(int number, String deposit, int siteX, int siteZ, List<Wash> washes, List<Find> finds,
        Optional<PastedMap> map) {
    public static final Codec<Page> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("number").forGetter(Page::number),
            Codec.STRING.fieldOf("deposit").forGetter(Page::deposit),
            Codec.INT.fieldOf("site_x").forGetter(Page::siteX),
            Codec.INT.fieldOf("site_z").forGetter(Page::siteZ),
            Wash.CODEC.listOf().fieldOf("washes").forGetter(Page::washes),
            Find.CODEC.listOf().fieldOf("finds").forGetter(Page::finds),
            PastedMap.CODEC.optionalFieldOf("map").forGetter(Page::map)).apply(instance, Page::new));

    /**
     * Tells whether a survey map is glued onto the page.
     *
     * @return true with a survey map, false with a plain map or none
     */
    public boolean surveyed() {
        return map.flatMap(PastedMap::mark).isPresent();
    }

    /**
     * Lists the grains of all washes.
     *
     * @return indicator ids
     */
    public Set<String> grains() {
        return washes.stream().flatMap(wash -> wash.grains().tenths().keySet().stream()).collect(Collectors.toSet());
    }

    /**
     * Adds a wash; an earlier wash of the same block is dropped.
     *
     * @param wash the wash
     * @return the changed page
     */
    Page with(Wash wash) {
        List<Wash> changed = new ArrayList<>(washes);
        changed.removeIf(old -> old.pos().equals(wash.pos()));
        changed.add(wash);
        return new Page(number, deposit, siteX, siteZ, List.copyOf(changed), finds, map);
    }

    /**
     * Adds a find unless its part of the occurrence is already flagged.
     *
     * @param site the occurrence and the part the block belongs to
     * @param pos the mined block
     * @return the changed page, or this page
     */
    Page with(Site site, BlockPos pos) {
        boolean flagged = site.loose() ? !finds.isEmpty()
                : finds.stream().anyMatch(find -> find.flagX() == site.flagX() && find.flagZ() == site.flagZ());
        if (flagged) {
            return this;
        }
        List<Find> changed = new ArrayList<>(finds);
        changed.add(new Find(pos, site.flagX(), site.flagZ()));
        return new Page(number, deposit, siteX, siteZ, washes, List.copyOf(changed), map);
    }

    /**
     * Glues a map onto the page in place of the old one.
     *
     * @param pasted the map
     * @return the changed page
     */
    Page with(PastedMap pasted) {
        return new Page(number, deposit, siteX, siteZ, washes, finds, Optional.of(pasted));
    }
}

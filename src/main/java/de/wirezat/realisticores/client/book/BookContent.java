package de.wirezat.realisticores.client.book;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.RealisticOres;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * How the book is built; its texts come from the language files.
 *
 * @param nodes places of the general nodes on the overview, by name
 * @param deposits the deposits
 * @param entries the entries about ores
 * @param questions ids of the deposits with an open question, in the order of the history page
 * @param guidePages number of pages of each chapter of the guide
 */
public record BookContent(Map<String, Spot> nodes, List<DepositNode> deposits, List<Entry> entries,
        List<String> questions, List<Integer> guidePages) {
    public static final Codec<BookContent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Spot.CODEC).fieldOf("nodes").forGetter(BookContent::nodes),
            DepositNode.CODEC.listOf().fieldOf("deposits").forGetter(BookContent::deposits),
            Entry.CODEC.listOf().fieldOf("entries").forGetter(BookContent::entries),
            Codec.STRING.listOf().fieldOf("questions").forGetter(BookContent::questions),
            Codec.INT.listOf().fieldOf("guidePages").forGetter(BookContent::guidePages))
            .apply(instance, BookContent::new));

    private static final Logger LOGGER = LoggerFactory.getLogger(BookContent.class);
    private static final ResourceLocation FILE =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "book/book.json");

    private static BookContent current = new BookContent(Map.of(), List.of(), List.of(), List.of(), List.of());

    /**
     * A place on the overview.
     *
     * @param x X in pixels
     * @param y Y in pixels
     */
    public record Spot(int x, int y) {
        static final Codec<Spot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("x").forGetter(Spot::x), Codec.INT.fieldOf("y").forGetter(Spot::y))
                .apply(instance, Spot::new));
    }

    /**
     * The node of a deposit.
     *
     * @param id deposit id
     * @param always whether its second hint is shown from the start
     * @param x X on the overview in pixels
     * @param y Y on the overview in pixels
     */
    public record DepositNode(String id, boolean always, int x, int y) {
        static final Codec<DepositNode> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(DepositNode::id),
                Codec.BOOL.optionalFieldOf("always", false).forGetter(DepositNode::always),
                Codec.INT.fieldOf("x").forGetter(DepositNode::x), Codec.INT.fieldOf("y").forGetter(DepositNode::y))
                .apply(instance, DepositNode::new));
    }

    /**
     * An entry about one or several related ores.
     *
     * @param id entry id
     * @param ores ids of its ores
     * @param deposit id of the deposit it hangs on
     * @param x X on the overview in pixels
     * @param y Y on the overview in pixels
     * @param pictures recipes shown on its page
     */
    public record Entry(String id, List<String> ores, String deposit, int x, int y, List<Picture> pictures) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(Entry::id),
                Codec.STRING.listOf().fieldOf("ores").forGetter(Entry::ores),
                Codec.STRING.fieldOf("deposit").forGetter(Entry::deposit),
                Codec.INT.fieldOf("x").forGetter(Entry::x), Codec.INT.fieldOf("y").forGetter(Entry::y),
                Picture.CODEC.listOf().optionalFieldOf("pictures", List.of()).forGetter(Entry::pictures))
                .apply(instance, Entry::new));
    }

    /**
     * A drawn recipe.
     *
     * @param station id of the block it is made in
     * @param recipe id of the recipe, empty for the anvil
     * @param input first ingredient
     * @param extra second ingredient
     * @param output result
     */
    public record Picture(ResourceLocation station, Optional<ResourceLocation> recipe, Amount input,
            Optional<Amount> extra, Amount output) {
        static final Codec<Picture> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("station").forGetter(Picture::station),
                ResourceLocation.CODEC.optionalFieldOf("recipe").forGetter(Picture::recipe),
                Amount.CODEC.fieldOf("input").forGetter(Picture::input),
                Amount.CODEC.optionalFieldOf("extra").forGetter(Picture::extra),
                Amount.CODEC.fieldOf("output").forGetter(Picture::output)).apply(instance, Picture::new));
    }

    /**
     * An item by name, in the game or not.
     *
     * @param item item id
     * @param count how many
     */
    public record Amount(ResourceLocation item, int count) {
        static final Codec<Amount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Amount::item),
                Codec.INT.fieldOf("count").forGetter(Amount::count)).apply(instance, Amount::new));
    }

    /**
     * Gives the loaded content.
     *
     * @return the content of the current resource packs
     */
    public static BookContent current() {
        return current;
    }

    /**
     * Loads the content; a broken file is logged and leaves the last one in place.
     *
     * @param resources the resource packs
     */
    public static void load(ResourceManager resources) {
        try (Reader reader = resources.openAsReader(FILE)) {
            current = CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow(JsonParseException::new);
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Cannot load {}", FILE, e);
        }
    }
}

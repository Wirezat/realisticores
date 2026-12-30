package de.wirezat.realisticores.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.DynamicOps;
import de.wirezat.realisticores.book.MapPasting.Verdict;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.junit.jupiter.api.Test;

class MapPastingTest {
    private static MapItemSavedData map(int x, int z) {
        return MapItemSavedData.createFresh(x, z, (byte) 0, true, false, Level.OVERWORLD);
    }

    @Test
    void aPlainMapMustCoverPartOfThePage() {
        assertEquals(Verdict.PASTE, MapPasting.judge(map(0, 0), false, List.of(new BlockPos(5, 63, 5)), false, false));
        assertEquals(Verdict.NOT_COVERED,
                MapPasting.judge(map(0, 0), false, List.of(new BlockPos(900, 63, 5)), false, false));
        assertEquals(Verdict.OPEN_PLACE, MapPasting.judge(map(0, 0), false, null, false, false));
    }

    @Test
    void aPlainMapReplacesOnlyPlainMaps() {
        List<BlockPos> marks = List.of(new BlockPos(5, 63, 5));
        assertEquals(Verdict.REPLACE, MapPasting.judge(map(0, 0), false, marks, true, false));
        assertEquals(Verdict.HAS_SURVEY, MapPasting.judge(map(0, 0), false, marks, true, true));
        assertEquals(Verdict.FINDS_PAGE, MapPasting.judge(map(0, 0), true, null, false, false));
    }

    @Test
    void aFilledSurveyMapNamesItsDeposit() {
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        assertEquals(Optional.empty(), MapPasting.surveyedDeposit(map));
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.realisticores.granite_greisen_map.filled"));
        map.set(DataComponents.CUSTOM_NAME, Component.literal("Tin!"));
        assertEquals(Optional.of("granite_greisen"), MapPasting.surveyedDeposit(map));
    }

    @Test
    void aReplacedMapComesBackAsItWas() {
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        map.set(DataComponents.MAP_ID, new MapId(7));
        map.set(DataComponents.CUSTOM_NAME, Component.literal("Treasure"));
        MapItemSavedData.addTargetDecoration(map, new BlockPos(20, 0, 30), "+", MapDecorationTypes.RED_X);
        PastedMap pasted = PastedMap.of(map, map(0, 0), Optional.empty());
        DynamicOps<Tag> ops = NbtOps.INSTANCE;
        PastedMap loaded = PastedMap.CODEC.parse(ops, PastedMap.CODEC.encodeStart(ops, pasted).getOrThrow())
                .getOrThrow();
        assertEquals(new PastedMap.Mark(false, 20, 30), MapPasting.mark(loaded.toStack(), map(0, 0)));
        assertEquals("Treasure", loaded.toStack().getHoverName().getString());
        assertEquals(new MapId(7), loaded.toStack().get(DataComponents.MAP_ID));
    }
}

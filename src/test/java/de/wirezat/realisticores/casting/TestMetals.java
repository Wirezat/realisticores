package de.wirezat.realisticores.casting;

import java.util.Optional;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/** A metal of another mod for tests. */
public final class TestMetals {
    public static final MoltenMetal FOREIGN = new MoltenMetal("foreign", "test_foreign",
            () -> new CastItems(Optional.empty(), Items.NETHER_BRICK, Optional.of(Items.AIR)), () -> Fluids.WATER);

    static {
        MoltenMetals.join(FOREIGN);
    }

    private TestMetals() {
    }
}

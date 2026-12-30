package de.wirezat.realisticores;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of the player's own client in {@code realisticores/client.toml}. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue PAN_ANIMATION;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        PAN_ANIMATION = builder
                .comment("Water in a carried pan moves with the player and circles with the sediment while washing.",
                        "Off: the water lies still without a sound and the pan is held still while washing.")
                .define("panAnimation", true);
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}

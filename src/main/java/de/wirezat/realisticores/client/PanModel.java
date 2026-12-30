package de.wirezat.realisticores.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.wirezat.realisticores.indicator.PanItem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.geometry.UnbakedGeometryHelper;
import org.jetbrains.annotations.Nullable;

/** Model of a pan that shows its content as layers over the picture of the empty pan. */
final class PanModel extends BakedModelWrapper<BakedModel> {
    private final Function<Material, TextureAtlasSprite> sprites;
    private final Map<PanLayer, BakedModel> layers = new HashMap<>();
    private final ItemOverrides overrides = new ItemOverrides() {
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                @Nullable LivingEntity entity, int seed) {
            int water = PanItem.water(stack);
            return filled(PanMotions.wash(entity, stack).map(wash -> wash.frame(water))
                    .or(() -> PanMotions.of(entity, stack).map(slosh -> slosh.frame(water)))
                    .orElseGet(() -> PanFrame.still(water)));
        }
    };

    /**
     * Creates the model.
     *
     * @param pan model of the empty pan
     * @param sprites lookup of the sprites in the atlases
     */
    PanModel(BakedModel pan, Function<Material, TextureAtlasSprite> sprites) {
        super(pan);
        this.sprites = sprites;
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    /**
     * Gives the model of a pan with content.
     *
     * @param frame what lies in the pan
     * @return the pan with its layers, the plain pan without any
     */
    private BakedModel filled(PanFrame frame) {
        if (frame.layers().isEmpty()) {
            return originalModel;
        }
        return new Filled(originalModel, Stream.concat(Stream.of(originalModel),
                frame.layers().stream().map(layer -> layers.computeIfAbsent(layer, this::bake))).toList());
    }

    /**
     * Bakes one layer.
     *
     * @param layer the layer
     * @return a flat item model of its sprite in its colour
     */
    private BakedModel bake(PanLayer layer) {
        TextureAtlasSprite sprite = sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, layer.sprite()));
        List<BakedQuad> quads = UnbakedGeometryHelper.bakeElements(
                UnbakedGeometryHelper.createUnbakedItemElements(0, sprite), material -> sprite,
                BlockModelRotation.X0_Y0);
        return new Layer(originalModel, QuadTransformers.applyingColor(layer.color()).process(quads));
    }

    /** A pan and its layers, drawn one after the other. */
    private static final class Filled extends BakedModelWrapper<BakedModel> {
        private final List<BakedModel> passes;

        /**
         * Creates the model.
         *
         * @param pan model of the empty pan
         * @param passes the pan and its layers from bottom to top
         */
        Filled(BakedModel pan, List<BakedModel> passes) {
            super(pan);
            this.passes = passes;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            super.applyTransform(context, pose, leftHand);
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return passes;
        }
    }

    /** One layer, with the render type of the pan. */
    private static final class Layer extends BakedModelWrapper<BakedModel> {
        private final List<BakedQuad> quads;

        /**
         * Creates the model.
         *
         * @param pan model of the empty pan
         * @param quads faces of the layer
         */
        Layer(BakedModel pan, List<BakedQuad> quads) {
            super(pan);
            this.quads = quads;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }
    }
}

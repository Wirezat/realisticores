package de.wirezat.realisticores.client;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.ModParticles;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.ModCasting;
import de.wirezat.realisticores.casting.MoltenMetal;
import de.wirezat.realisticores.casting.MoltenMetals;
import de.wirezat.realisticores.client.book.BookClient;
import de.wirezat.realisticores.client.book.BookContent;
import de.wirezat.realisticores.client.casting.MoldRenderer;
import de.wirezat.realisticores.client.casting.TundishRenderer;
import de.wirezat.realisticores.client.machine.CrucibleRenderer;
import de.wirezat.realisticores.client.machine.CrystalPressRenderer;
import de.wirezat.realisticores.client.machine.MachineEffects;
import de.wirezat.realisticores.client.machine.MachineSheets;
import de.wirezat.realisticores.client.machine.PhlegethonForgeRenderer;
import de.wirezat.realisticores.client.machine.ShaftFurnaceRenderer;
import de.wirezat.realisticores.client.machine.SmelterRenderer;
import de.wirezat.realisticores.indicator.PanTooltip;
import de.wirezat.realisticores.press.ModPress;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.Recycling;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client-only registration of screens, machine renderers, tooltips, colours, particles and the look of the pans. */
@EventBusSubscriber(modid = RealisticOres.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    /**
     * Registers the screens of the crystal press and the smelters.
     *
     * @param event the screen registration event
     */
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModPress.PRESS_MENU.get(), CrystalPressScreen::new);
        event.register(ModSmelter.SMELTER_MENU.get(), SmelterScreen::new);
    }

    /**
     * Registers the renderers of the machines, the tundish and the molds.
     *
     * @param event the renderer registration event
     */
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModSmelter.SMELTER_BLOCK_ENTITY.get(), context -> new SmelterRenderer());
        event.registerBlockEntityRenderer(ModPress.PRESS_BLOCK_ENTITY.get(), context -> new CrystalPressRenderer());
        event.registerBlockEntityRenderer(ModCasting.TUNDISH_BLOCK_ENTITY.get(), context -> new TundishRenderer());
        event.registerBlockEntityRenderer(ModCasting.MOLD_BLOCK_ENTITY.get(), context -> new MoldRenderer());
    }

    /**
     * Registers the models only the renderers of the machines use.
     *
     * @param event the model registration event
     */
    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(CrucibleRenderer.POT);
        event.register(CrucibleRenderer.HOT_POT);
        event.register(ShaftFurnaceRenderer.LUMPS);
        event.register(ShaftFurnaceRenderer.HOT_LUMPS);
        event.register(PhlegethonForgeRenderer.PAN);
        event.register(PhlegethonForgeRenderer.HOT_PAN);
        event.register(PhlegethonForgeRenderer.GRATE);
        event.register(PhlegethonForgeRenderer.HOT_GRATE);
    }

    /**
     * Registers the picture in the pan's tooltip.
     *
     * @param event the tooltip factory registration event
     */
    @SubscribeEvent
    public static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(PanTooltip.class, ClientPanTooltip::new);
    }

    /**
     * Registers the colours of coaly grass blocks and the plants on them.
     *
     * @param event the block colour registration event
     */
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        SoilTint.blocks(event);
    }

    /**
     * Registers the colours of coaly grass block items.
     *
     * @param event the item colour registration event
     */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        SoilTint.items(event);
    }

    /**
     * Registers the sparks of the placers and the sparks and flames of the machines.
     *
     * @param event the particle provider registration event
     */
    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.GLITTER.get(), GlitterParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SPARK.get(), SparkParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VAPOR.get(), VaporParticle.Provider::new);
    }

    /**
     * Registers how the pans are held and how molten metals look.
     *
     * @param event the client extension registration event
     */
    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        PanItemExtensions extensions = new PanItemExtensions();
        ModItems.PANS.forEach(pan -> event.registerItem(extensions, pan.get()));
        MoltenMetals.all().stream().filter(MoltenMetal::isMade).forEach(metal ->
                event.registerFluidType(new MoltenLook(metal), metal.source().get().getFluidType()));
    }

    /**
     * Drops the sediment colours and the pictures of the machines and reads the field book whenever the resource packs
     * are loaded again.
     *
     * @param event the reload listener registration event
     */
    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> PanMotions.forgetColors());
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MachineSheets.forget());
        event.registerReloadListener((ResourceManagerReloadListener) BookContent::load);
    }

    /**
     * Forgets what the furnaces melt down whenever the server sends its recipes.
     *
     * @param event the recipe event
     */
    @SubscribeEvent
    public static void forgetRecipes(RecipesUpdatedEvent event) {
        Recycling.forget();
    }

    /**
     * Forgets the field book and the captive nether stars when the player leaves the world.
     *
     * @param event the logout event
     */
    @SubscribeEvent
    public static void forgetWorld(ClientPlayerNetworkEvent.LoggingOut event) {
        BookClient.forget();
        MachineEffects.forget();
    }

    /**
     * Replaces the models of the pans with models that show their content.
     *
     * @param event the model baking event
     */
    @SubscribeEvent
    public static void wrapPanModels(ModelEvent.ModifyBakingResult event) {
        ModItems.PANS.forEach(pan -> event.getModels().computeIfPresent(ModelResourceLocation.inventory(pan.getId()),
                (id, model) -> new PanModel(model, event.getTextureGetter())));
    }
}

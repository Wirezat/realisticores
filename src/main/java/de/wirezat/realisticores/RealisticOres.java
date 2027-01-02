package de.wirezat.realisticores;

import de.wirezat.realisticores.advancement.AdvancementEvents;
import de.wirezat.realisticores.advancement.ModTriggers;
import de.wirezat.realisticores.book.ModBook;
import de.wirezat.realisticores.casting.ModCasting;
import de.wirezat.realisticores.casting.MoltenMetals;
import de.wirezat.realisticores.coal.PlacePieces;
import de.wirezat.realisticores.forge.ForgingEvents;
import de.wirezat.realisticores.indicator.ModPan;
import de.wirezat.realisticores.indicator.TrailEffects;
import de.wirezat.realisticores.ley.Leys;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.placer.PlacerTrails;
import de.wirezat.realisticores.press.ModPress;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.Recycling;
import de.wirezat.realisticores.smelter.SlagQuenching;
import de.wirezat.realisticores.survey.SurveyEvents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;

@Mod(RealisticOres.MOD_ID)
public class RealisticOres {
    public static final String MOD_ID = "realisticores";

    /**
     * Registers configs, registries and event listeners of the mod.
     *
     * @param modBus the mod event bus
     * @param container the mod container
     */
    public RealisticOres(IEventBus modBus, ModContainer container) {
        Deposits.validate(OreConfig.registry(), Deposits.ALL);
        container.registerConfig(ModConfig.Type.COMMON, OreConfig.SPEC, "realisticores/main.toml");
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, "realisticores/client.toml");
        modBus.addListener((ModConfigEvent.Loading event) -> invalidateConfig());
        modBus.addListener((ModConfigEvent.Reloading event) -> invalidateConfig());
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModTabs.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModTabs::registerSubTabs));
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(SlagQuenching::register));
        ModFeatures.register(modBus);
        ModParticles.register(modBus);
        ModMapDecorations.register(modBus);
        ModConditions.register(modBus);
        ModTriggers.register(modBus);
        ModPress.register(modBus);
        ModSmelter.register(modBus);
        ModCasting.register(modBus);
        ForgingEvents.register(modBus);
        ModPan.register(modBus);
        ModBook.register(modBus);
        NeoForge.EVENT_BUS.addListener(TrailEffects::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AdvancementEvents::onBreak);
        NeoForge.EVENT_BUS.addListener(AdvancementEvents::onLogin);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> invalidateConfig());
        NeoForge.EVENT_BUS.addListener(Leys::onLevelLoad);
        NeoForge.EVENT_BUS.addListener(Leys::onServerStopped);
        NeoForge.EVENT_BUS.addListener(PlacePieces::onUse);
        NeoForge.EVENT_BUS.addListener(SurveyEvents::onTrades);
        NeoForge.EVENT_BUS.addListener(MineralTrades::onTrades);
        NeoForge.EVENT_BUS.addListener(SurveyEvents::onLoot);
        NeoForge.EVENT_BUS.addListener(ForeignCooking::onReload);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ForeignCooking::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RealisticOres::findMetals);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (TagsUpdatedEvent event) -> Recycling.forget());
        NeoForge.EVENT_BUS.addListener((DataMapsUpdatedEvent event) -> Recycling.forget());
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                LocateDepositCommand.register(event.getDispatcher()));
    }

    /**
     * Looks for the molten metals in the new tags.
     *
     * @param event the tag event
     */
    private static void findMetals(TagsUpdatedEvent event) {
        if (event.shouldUpdateStaticData()) {
            MoltenMetals.find();
            Recycling.forget();
        }
    }

    /**
     * Drops the resolved config and the cached generator objects of every deposit.
     */
    private static void invalidateConfig() {
        OreConfig.invalidate();
        Deposits.ALL.forEach(DepositType::invalidate);
        PlacerTrails.SHARED.invalidate();
    }
}

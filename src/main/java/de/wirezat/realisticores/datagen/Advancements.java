package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.advancement.DepositFinds;
import de.wirezat.realisticores.advancement.MinedBlockTrigger;
import de.wirezat.realisticores.advancement.ModTriggers;
import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.bogiron.BogIronDeposit;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.coal.CoalBasin;
import de.wirezat.realisticores.evaporite.EvaporiteBasin;
import de.wirezat.realisticores.greisen.GraniteGreisen;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.ironformation.IronFormationDeposit;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.mafic.MaficIntrusion;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.porphyry.PorphyryCopper;
import de.wirezat.realisticores.saltpan.SaltPan;
import de.wirezat.realisticores.survey.SurveyMaps;
import de.wirezat.realisticores.veins.OreVeins;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Generates the advancement tree: finds of every deposit, panning, survey maps and machines. */
public final class Advancements implements AdvancementProvider.AdvancementGenerator {
    @Override
    public void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver,
            ExistingFileHelper files) {
        new Tree(saver, files).generate();
    }

    /**
     * Writes the advancements of one run.
     *
     * @param saver takes the finished advancements
     * @param files knows the advancements already written
     */
    private record Tree(Consumer<AdvancementHolder> saver, ExistingFileHelper files) {
        /** Writes every advancement, parents before children. */
        private void generate() {
            AdvancementHolder root = save("root", Advancement.Builder.advancement()
                    .display(ModBlocks.MALACHITE_ORE, title("root"), description("root"),
                            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/block/taconite.png"),
                            AdvancementType.TASK, false, false, false)
                    .addCriterion("root", PlayerTrigger.TriggerInstance.tick()));

            AdvancementHolder pan = task("pan", root, ModItems.WOODEN_PAN,
                    has(ModItems.PANS.toArray(ItemLike[]::new)));
            AdvancementHolder grains = task("grains", pan, ModItems.CHROMITE, done(ModTriggers.WASHED_GRAINS));
            deposit("beach_placer", grains, ModBlocks.HEAVY_MINERAL_SAND, BeachPlacer.ID);
            AdvancementHolder map = task("map", grains, ModItems.KIMBERLITE_MAP, done(ModTriggers.USED_SURVEY_MAP));
            Advancement.Builder all = builder("all", map, AdvancementType.CHALLENGE, ModItems.PORPHYRY_MAP);
            SurveyMaps.ALL.forEach(entry -> all.addCriterion(entry.depositId(),
                    MinedBlockTrigger.mined(DepositFinds.blocks(entry.depositId()))));
            save("all", all);

            AdvancementHolder saltPan = deposit("salt_pan", root, ModBlocks.SALT_CRUST, SaltPan.ID);
            AdvancementHolder evaporite = deposit("evaporite", saltPan, ModBlocks.ROCK_SALT, EvaporiteBasin.ID);
            goal("emerald", evaporite, ModBlocks.CALCITE_EMERALD_ORE, mined(ModBlocks.CALCITE_EMERALD_ORE));

            AdvancementHolder coal = deposit("coal_basin", root, ModBlocks.COAL_SEAM, CoalBasin.ID);
            task("anthracite", coal, ModBlocks.ANTHRACITE_SEAM, mined(ModBlocks.ANTHRACITE_SEAM));

            AdvancementHolder laterite = deposit("laterite", root, ModBlocks.BAUXITE_ORE, Laterite.ID);
            AdvancementHolder ophiolite = deposit("ophiolite", laterite, ModBlocks.SERPENTINITE, Ophiolite.ID);
            AdvancementHolder mafic = deposit("mafic", ophiolite, ModBlocks.PENTLANDITE_ORE, MaficIntrusion.ID);
            goal("platinum", mafic, ModBlocks.PLATINUM_REEF_ORE, mined(ModBlocks.PLATINUM_REEF_ORE));

            AdvancementHolder porphyry = deposit("porphyry", root, ModBlocks.MALACHITE_ORE, PorphyryCopper.ID);
            AdvancementHolder crucible = task("crucible", porphyry, ModBlocks.CRUCIBLE, has(ModBlocks.CRUCIBLE));
            AdvancementHolder greisen = deposit("greisen", crucible, ModBlocks.GREISEN_CASSITERITE_ORE,
                    GraniteGreisen.ID);
            AdvancementHolder veins = deposit("ore_veins", greisen, ModBlocks.VEIN_QUARTZ_SILVER_ORE, OreVeins.ID);
            goal("cinnabar", veins, ModBlocks.VEIN_QUARTZ_CINNABAR_ORE, mined(ModBlocks.VEIN_QUARTZ_CINNABAR_ORE,
                    ModBlocks.SINTER_CINNABAR_ORE, ModBlocks.BLEACHED_ANDESITE_CINNABAR_ORE));

            AdvancementHolder anvil = task("bronze_anvil", greisen, ModBlocks.BRONZE_ANVIL,
                    has(ModBlocks.BRONZE_ANVIL));
            AdvancementHolder furnace = task("shaft_furnace", anvil, ModBlocks.SHAFT_FURNACE,
                    has(ModBlocks.SHAFT_FURNACE));
            goal("phlegethon_forge", furnace, ModBlocks.PHLEGETHON_FORGE, has(ModBlocks.PHLEGETHON_FORGE));
            AdvancementHolder bogIron = deposit("bog_iron", furnace, ModBlocks.BOG_IRON_ORE, BogIronDeposit.ID);
            AdvancementHolder iron = goal("iron", bogIron, Items.IRON_INGOT, done(ModTriggers.FORGED_IRON));

            task("casting", iron, ModBlocks.MOLDS.get(Mold.INGOT), done(ModTriggers.CAST_INGOT));
            AdvancementHolder formation = deposit("iron_formation", iron, ModBlocks.HEMATITE_ORE,
                    IronFormationDeposit.ID);
            task("tigers_eye", formation, ModBlocks.TIGERS_EYE_ORE, mined(ModBlocks.TIGERS_EYE_ORE));
            AdvancementHolder kimberlite = deposit("kimberlite", iron, ModBlocks.PERIDOT_ORE, KimberlitePipe.ID);
            AdvancementHolder diamond = goal("diamond", kimberlite, ModItems.NATURAL_DIAMOND,
                    mined(ModBlocks.KIMBERLITE_DIAMOND_ORE));
            goal("press", diamond, ModBlocks.CRYSTAL_PRESS, done(ModTriggers.PRESSED_DIAMOND));
            AdvancementHolder impact = deposit("impact", iron, ModBlocks.METEORITE, ImpactCrater.ID);
            goal("ley_line", impact, ModBlocks.LEY_STONE,
                    MinedBlockTrigger.mined(DepositFinds.blocks(LeyLineDeposit.ID)));
        }

        /**
         * Writes the advancement for the first find of a deposit.
         *
         * @param id advancement id
         * @param parent parent in the tree
         * @param icon shown item
         * @param depositId id of the deposit
         * @return the written advancement
         */
        private AdvancementHolder deposit(String id, AdvancementHolder parent, ItemLike icon, String depositId) {
            return task(id, parent, icon, MinedBlockTrigger.mined(DepositFinds.blocks(depositId)));
        }

        /**
         * Writes an advancement in a plain frame.
         *
         * @param id advancement id
         * @param parent parent in the tree
         * @param icon shown item
         * @param criterion what the player must do
         * @return the written advancement
         */
        private AdvancementHolder task(String id, AdvancementHolder parent, ItemLike icon, Criterion<?> criterion) {
            return save(id, builder(id, parent, AdvancementType.TASK, icon).addCriterion(id, criterion));
        }

        /**
         * Writes an advancement in a goal frame.
         *
         * @param id advancement id
         * @param parent parent in the tree
         * @param icon shown item
         * @param criterion what the player must do
         * @return the written advancement
         */
        private AdvancementHolder goal(String id, AdvancementHolder parent, ItemLike icon, Criterion<?> criterion) {
            return save(id, builder(id, parent, AdvancementType.GOAL, icon).addCriterion(id, criterion));
        }

        /**
         * Writes an advancement.
         *
         * @param id advancement id
         * @param builder the advancement
         * @return the written advancement
         */
        private AdvancementHolder save(String id, Advancement.Builder builder) {
            return builder.save(saver, ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, id), files);
        }
    }

    /**
     * Starts an advancement below the root that shows a toast and a chat message.
     *
     * @param id advancement id
     * @param parent parent in the tree
     * @param type frame of the icon
     * @param icon shown item
     * @return the advancement without criteria
     */
    private static Advancement.Builder builder(String id, AdvancementHolder parent, AdvancementType type,
            ItemLike icon) {
        return Advancement.Builder.advancement().parent(parent)
                .display(icon, title(id), description(id), null, type, true, true, false);
    }

    /**
     * Gives the title of an advancement.
     *
     * @param id advancement id
     * @return the translatable title
     */
    private static Component title(String id) {
        return Component.translatable("advancements.realisticores." + id + ".title");
    }

    /**
     * Gives the description of an advancement.
     *
     * @param id advancement id
     * @return the translatable description
     */
    private static Component description(String id) {
        return Component.translatable("advancements.realisticores." + id + ".description");
    }

    /**
     * Creates a criterion met by holding one of some items.
     *
     * @param items items that count
     * @return the criterion
     */
    private static Criterion<?> has(ItemLike... items) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(items));
    }

    /**
     * Creates a criterion met by mining one of some blocks.
     *
     * @param blocks blocks that count
     * @return the criterion
     */
    @SafeVarargs
    private static Criterion<?> mined(Supplier<? extends Block>... blocks) {
        return MinedBlockTrigger.mined(List.of(blocks).stream().<Block>map(Supplier::get).toList());
    }

    /**
     * Creates a criterion met each time a trigger without conditions fires.
     *
     * @param trigger the trigger
     * @return the criterion
     */
    private static Criterion<?> done(Supplier<PlayerTrigger> trigger) {
        return trigger.get().createCriterion(new PlayerTrigger.TriggerInstance(Optional.empty()));
    }
}

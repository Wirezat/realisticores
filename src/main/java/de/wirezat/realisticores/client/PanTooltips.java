package de.wirezat.realisticores.client;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.indicator.PanItem;
import de.wirezat.realisticores.indicator.PanTooltip;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Explains the enchantments and the overview on the pan's tooltip and stretches its picture to its width. */
@EventBusSubscriber(modid = RealisticOres.MOD_ID, value = Dist.CLIENT)
public final class PanTooltips {
    private static final Map<ResourceKey<Enchantment>, String> LINES = Map.of(
            Enchantments.EFFICIENCY, "tooltip.realisticores.pan.efficiency",
            Enchantments.FORTUNE, "tooltip.realisticores.pan.fortune",
            Enchantments.SILK_TOUCH, "tooltip.realisticores.pan.silk_touch");

    private static final String HINT_KEY = "tooltip.realisticores.pan.hint";

    private PanTooltips() {
    }

    /**
     * Adds a line for each enchantment of a pan that changes its meaning on the pan, then the hint to its overview.
     *
     * @param event the tooltip event
     */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof PanItem)) {
            return;
        }
        event.getItemStack().getTagEnchantments().keySet().forEach(holder -> holder.unwrapKey()
                .map(LINES::get)
                .ifPresent(key -> event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.GRAY))));
        event.getToolTip().add(Component.translatable(HINT_KEY).withStyle(ChatFormatting.DARK_GRAY));
    }

    /**
     * Tells the pan's picture how wide the text around it is.
     *
     * @param event the tooltip gathering event
     */
    @SubscribeEvent
    public static void onGather(RenderTooltipEvent.GatherComponents event) {
        if (!(event.getItemStack().getItem() instanceof PanItem)) {
            return;
        }
        int widest = event.getTooltipElements().stream().flatMap(element -> element.left().stream())
                .mapToInt(Minecraft.getInstance().font::width).max().orElse(0);
        int textWidth = Math.min(widest, event.getScreenWidth() / 2);
        event.getTooltipElements().replaceAll(element -> element.mapRight(picture -> picture instanceof PanTooltip pan
                ? new PanTooltip(pan.water(), textWidth) : picture));
    }
}

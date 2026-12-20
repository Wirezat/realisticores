package de.wirezat.realisticores.indicator;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * What the pan shows on hover.
 *
 * @param water filling of the pan in percent
 * @param textWidth width in pixels of the widest text line around the picture, 0 if unknown
 */
public record PanTooltip(int water, int textWidth) implements TooltipComponent {
}

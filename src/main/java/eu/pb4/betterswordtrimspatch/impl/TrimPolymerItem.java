package eu.pb4.betterswordtrimspatch.impl;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Polymer overlay for the sword trim mod's modded items. The mod only registers one modded item
 * (the smithing template); trimmed swords are plain vanilla swords carrying an item_model component
 * and are handled separately (they render natively, and get their tooltip via ITEM_MODIFICATION_EVENT).
 *
 * <p>Note: {@code ITEM_MODIFICATION_EVENT} is NOT fired for items registered through
 * {@code registerOverlay}, so the template's trim tooltip and texture must be supplied here.
 */
public final class TrimPolymerItem implements PolymerItem {
	static boolean isTemplate(Identifier id) {
		return id.getPath().endsWith("_armor_trim_smithing_template");
	}

	@Override
	public Item getPolymerItem(ItemStack stack, PacketContext context) {
		return Items.PAPER;
	}

	@Override
	public Identifier getPolymerItemModel(ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
		// The modded item's client model lives at assets/<ns>/items/<path>.json — i.e. its own id.
		return BuiltInRegistries.ITEM.getKey(stack.getItem());
	}

	@Override
	public void modifyBasePolymerItemStack(ItemStack out, ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
		var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (isTemplate(id)) {
			out.set(DataComponents.CUSTOM_NAME, Component.literal(templateName(id)).withStyle(s -> s.withItalic(false)));
		}
	}

	@Override
	public void modifyClientTooltip(List<Component> tooltip, ItemStack stack, PacketContext context) {
		if (tooltip.stream().anyMatch(line -> line.getString().contains("Applies to:"))) {
			return;
		}
		int index = Math.min(1, tooltip.size());
		tooltip.add(index++, Component.literal("Smithing Template").withStyle(ChatFormatting.GRAY));
		tooltip.add(index++, Component.empty());
		tooltip.add(index++, Component.literal("Applies to:").withStyle(ChatFormatting.GRAY));
		tooltip.add(index++, Component.literal(" Swords & Armour").withStyle(ChatFormatting.BLUE));
		tooltip.add(index++, Component.literal("Ingredients:").withStyle(ChatFormatting.GRAY));
		tooltip.add(index++, Component.literal(" Ingots & Crystals").withStyle(ChatFormatting.BLUE));
		tooltip.add(index, Component.literal("Crafts 2: 4 Copper, 2 Emeralds, 1 Diamond").withStyle(ChatFormatting.DARK_GRAY));
	}

	static String templateName(Identifier id) {
		return BetterSwordTrimsPolymerPatch.patternName(id.getPath()) + " Sword Trim";
	}
}

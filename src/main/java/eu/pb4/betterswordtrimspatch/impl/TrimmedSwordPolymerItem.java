package eu.pb4.betterswordtrimspatch.impl;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.lang.reflect.Method;
import java.util.List;

public final class TrimmedSwordPolymerItem implements PolymerItem {
	private final Item item;

	public TrimmedSwordPolymerItem(Item item) {
		this.item = item;
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return this.item;
	}

	@Override
	public void modifyClientTooltip(List<Component> tooltip, ItemStack itemStack, PacketContext context) {
		var trim = getTrim(itemStack);
		if (trim == null) {
			return;
		}

		appendTrimTooltip(tooltip, trim);
	}

	static void addTrimLore(ItemStack stack, String modelPath) {
		var trim = trimFromModelPath(modelPath);
		if (trim == null) {
			return;
		}

		stack.set(DataComponents.LORE, new ItemLore(List.of(
				Component.literal("Sword Trim:").withStyle(ChatFormatting.GRAY),
				Component.literal(" " + trim.material()).withStyle(trim.color()),
				Component.literal(" " + trim.description()).withStyle(trim.color())
		)));
	}

	static void appendTrimTooltip(List<Component> tooltip, SwordTrim trim) {
		if (tooltip.stream().anyMatch(line -> line.getString().equals("Sword Trim:"))) {
			return;
		}

		removeDuplicateTrimLines(tooltip);
		int index = Math.min(1, tooltip.size());
		tooltip.add(index++, Component.literal("Sword Trim:").withStyle(ChatFormatting.GRAY));
		tooltip.add(index++, Component.literal(" " + trim.material()).withStyle(trim.color()));
		tooltip.add(index, Component.literal(" " + trim.description()).withStyle(trim.color()));
	}

	private static void removeDuplicateTrimLines(List<Component> tooltip) {
		tooltip.removeIf(line -> {
			var text = line.getString();
			return text.equals("Upgrade:")
					|| text.endsWith(" Trim")
					|| text.equals("Area Damage")
					|| text.equals("Highlights Same Mobs")
					|| text.equals("Levitation on Hit")
					|| text.equals("More Experience")
					|| text.equals("Slowness on Hit")
					|| text.equals("Increased Durability");
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static SwordTrim getTrim(ItemStack stack) {
		for (DataComponentType<?> componentType : BetterSwordTrimsPolymerPatch.TRIM_COMPONENTS) {
			Object component = stack.get((DataComponentType) componentType);
			if (component == null) {
				continue;
			}

			var trim = trimFromIngredient(getString(component, "getIngredient"));
			if (trim != null) {
				return trim;
			}

			trim = trimFromIngredient(getString(component, "ingredient"));
			if (trim != null) {
				return trim;
			}
		}

		return null;
	}

	private static String getString(Object object, String methodName) {
		try {
			Method method = object.getClass().getMethod(methodName);
			Object value = method.invoke(object);
			return value instanceof String string ? string : null;
		} catch (ReflectiveOperationException ignored) {
			return null;
		}
	}

	private static SwordTrim trimFromIngredient(String ingredient) {
		return ingredient == null ? null : trimFromKey(ingredient.substring(ingredient.indexOf(':') + 1));
	}

	static SwordTrim trimFromModelPath(String modelPath) {
		var marker = "_sword_";
		var idx = modelPath.indexOf(marker);
		return trimFromKey(idx >= 0 ? modelPath.substring(idx + marker.length()) : modelPath);
	}

	private static SwordTrim trimFromKey(String key) {
		return switch (key) {
			case "crying_obsidian", "weeping_obsidian" -> new SwordTrim("Crying Obsidian", "3x3 area damage", ChatFormatting.DARK_PURPLE);
			case "lapis", "lapis_lazuli" -> new SwordTrim("Lapis Lazuli", "Highlights same mobs (45s)", ChatFormatting.BLUE);
			case "emerald" -> new SwordTrim("Emerald", "Levitation on hit (4s)", ChatFormatting.GREEN);
			case "quartz" -> new SwordTrim("Quartz", "Extra XP from kills", ChatFormatting.WHITE);
			case "redstone" -> new SwordTrim("Redstone", "Slowness on hit", ChatFormatting.RED);
			case "copper", "copper_ingot" -> new SwordTrim("Copper", "Increased durability", ChatFormatting.GOLD);
			default -> null;
		};
	}

	record SwordTrim(String material, String description, ChatFormatting color) {
	}
}

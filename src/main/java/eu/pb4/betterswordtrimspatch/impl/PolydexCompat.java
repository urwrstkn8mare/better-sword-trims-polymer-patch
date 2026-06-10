package eu.pb4.betterswordtrimspatch.impl;

import eu.pb4.polydex.api.v1.recipe.PageBuilder;
import eu.pb4.polydex.api.v1.recipe.PageIcons;
import eu.pb4.polydex.api.v1.recipe.PageTextures;
import eu.pb4.polydex.api.v1.recipe.PolydexCategory;
import eu.pb4.polydex.api.v1.recipe.PolydexEntry;
import eu.pb4.polydex.api.v1.recipe.PolydexIngredient;
import eu.pb4.polydex.api.v1.recipe.PolydexPage;
import eu.pb4.polydex.api.v1.recipe.PolydexStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional Polydex integration. Loaded only when the "polydex" mod is present.
 *
 * <p>Unlike the pickaxe mod, trimmed swords are NOT modded items — they are vanilla swords
 * (diamond_sword, ...) distinguished only by a {@code minecraft:item_model} component. Polydex keys
 * entries on the item's registry id, so every trim variant would collapse into the single base
 * sword entry. We give each a distinct entry id (the trim model id) via {@code registerEntryCreator}
 * on the vanilla base swords. The smithing template is a real modded item, registered through both
 * the creative-tab and item-registry paths so it always appears.
 */
final class PolydexCompat {
	private static final String TARGET = BetterSwordTrimsPolymerPatch.TARGET_MOD_ID;
	private static final Map<Identifier, Item> TEMPLATES = new LinkedHashMap<>();

	private static final List<Item> TRIMMABLE_BASES = List.of(
			Items.WOODEN_SWORD, Items.STONE_SWORD, Items.GOLDEN_SWORD,
			Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD);

	private PolydexCompat() {}

	static void register() {
		var log = BetterSwordTrimsPolymerPatch.LOGGER;
		log.info("[Polydex] registering sword-trim entry hooks");

		// The modded template item.
		BetterSwordTrimsPolymerPatch.forEachTargetEntry(BuiltInRegistries.ITEM, (id, item) -> {
			if (TrimPolymerItem.isTemplate(id)) {
				TEMPLATES.put(id, item);
			}
			PolydexEntry.registerEntryCreator(item, stack -> templateEntry(id, stack));
			PolydexEntry.registerBuilder(item, it -> List.of(templateEntry(id, it.getDefaultInstance())));
			log.info("[Polydex] hooked template entry for {}", id);
		});
		PolydexPage.register((server, consumer) -> TEMPLATES.forEach((id, item) ->
				consumer.accept(new TemplateRecipePage(id, item))));

		// Trimmed swords (vanilla item + item_model component).
		for (var base : TRIMMABLE_BASES) {
			PolydexEntry.registerEntryCreator(base, PolydexCompat::trimmedEntry);
		}
		log.info("[Polydex] hooked trimmed-sword creators for {} base items", TRIMMABLE_BASES.size());
	}

	private static PolydexEntry templateEntry(Identifier templateId, ItemStack source) {
		BetterSwordTrimsPolymerPatch.LOGGER.info("[Polydex] building template entry for {}", templateId);
		var display = source.copy();
		display.set(DataComponents.ITEM_MODEL, templateId);
		display.set(DataComponents.CUSTOM_NAME, name(TrimPolymerItem.templateName(templateId)));
		return PolydexEntry.of(templateId, display);
	}

	private static PolydexEntry trimmedEntry(ItemStack stack) {
		var model = stack.get(DataComponents.ITEM_MODEL);
		if (model == null || !TARGET.equals(model.getNamespace())) {
			// Not one of our trims (e.g. the plain vanilla sword): keep Polydex's default entry.
			return PolydexEntry.of(stack);
		}
		BetterSwordTrimsPolymerPatch.LOGGER.info("[Polydex] building trimmed entry for {}", model);
		var display = stack.copy();
		var material = BetterSwordTrimsPolymerPatch.materialName(model.getPath());
		display.set(DataComponents.CUSTOM_NAME,
				Component.empty().append(stack.getHoverName()).append(" (" + material + ")")
						.withStyle(s -> s.withItalic(false)));
		return PolydexEntry.of(model, display);
	}

	private static Component name(String text) {
		return Component.literal(text).withStyle(s -> s.withItalic(false));
	}

	private static final class TemplateRecipePage implements PolydexPage {
		private final Identifier id;
		private final ItemStack output;

		private TemplateRecipePage(Identifier templateId, Item template) {
			this.id = BetterSwordTrimsPolymerPatch.id(templateId.getPath() + "_crafting");
			this.output = template.getDefaultInstance();
			this.output.setCount(2);
			this.output.set(DataComponents.ITEM_MODEL, templateId);
			this.output.set(DataComponents.CUSTOM_NAME, name(TrimPolymerItem.templateName(templateId)));
		}

		@Override
		public Identifier identifier() {
			return this.id;
		}

		@Override
		public ItemStack typeIcon(ServerPlayer player) {
			return PageIcons.CRAFTING_TABLE_RECIPE_ICON;
		}

		@Override
		public ItemStack entryIcon(PolydexEntry entry, ServerPlayer player) {
			return this.output.copy();
		}

		@Override
		public Component texture(ServerPlayer player) {
			return PageTextures.CRAFTING;
		}

		@Override
		public void createPage(PolydexEntry entry, ServerPlayer player, PageBuilder builder) {
			builder.setIngredient(3, 1, new ItemStack(Items.COPPER_INGOT));
			builder.setIngredient(4, 1, new ItemStack(Items.EMERALD));
			builder.setIngredient(2, 2, new ItemStack(Items.COPPER_INGOT));
			builder.setIngredient(3, 2, new ItemStack(Items.DIAMOND));
			builder.setIngredient(4, 2, new ItemStack(Items.COPPER_INGOT));
			builder.setIngredient(2, 3, new ItemStack(Items.EMERALD));
			builder.setIngredient(3, 3, new ItemStack(Items.COPPER_INGOT));
			builder.setOutput(6, 2, this.output.copy());
		}

		@Override
		public List<PolydexIngredient<?>> ingredients() {
			return List.of(
					PolydexStack.of(new ItemStack(Items.COPPER_INGOT, 4)),
					PolydexStack.of(new ItemStack(Items.EMERALD, 2)),
					PolydexStack.of(Items.DIAMOND));
		}

		@Override
		public List<PolydexCategory> categories() {
			return List.of(PolydexCategory.CRAFTING);
		}

		@Override
		public boolean isOwner(MinecraftServer server, PolydexEntry entry) {
			return entry.identifier().equals(BuiltInRegistries.ITEM.getKey(this.output.getItem()));
		}
	}
}

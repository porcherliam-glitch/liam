package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** Crafts one thing again and again while a crafting table is open. */
public final class AutoCraftingModule extends Module {
	private static final Item[] PRODUCTS = {Items.END_CRYSTAL, Items.GOLDEN_APPLE, Items.RESPAWN_ANCHOR, Items.TNT, Items.TNT_MINECART, Items.ARROW, Items.TORCH, Items.IRON_BLOCK,
			Items.GOLD_BLOCK, Items.DIAMOND_BLOCK, Items.EMERALD_BLOCK, Items.STICK, Items.CHEST, Items.BONE_MEAL};

	private final ModeSetting product = mode("product", "Herstellen", "Endkristall", "Goldener Apfel", "Seelenanker", "TNT", "TNT-Lore", "Pfeil", "Fackel", "Eisenblock", "Goldblock",
			"Diamantblock", "Smaragdblock", "Stock", "Kiste", "Knochenmehl", "Anderes (unten)");
	private final TextSetting other = text("other", "Anderes Item", "", "zum Beispiel golden_carrot");
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 2, 1, 20, 1);
	private final NumberSetting most = number("most", "Aufhören nach (Stück, 0 = nie)", 0, 0, 2304, 16);
	private final BoolSetting close = bool("close", "Werkbank danach schließen", false);
	private final BoolSetting report = bool("report", "Am Ende melden, wie viele", true);
	private int made;
	private int wait;
	private boolean told;

	public AutoCraftingModule() {
		super("auto_crafting", "Auto Crafting", Category.PLAYER, "Stellt an der offenen Werkbank von selbst immer weiter her, auf Wunsch nur eine bestimmte Menge.");
	}

	private Item item() {
		return product.index() < PRODUCTS.length ? PRODUCTS[product.index()]
				: BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(other.get().trim().isEmpty() ? "air" : other.get().trim())).orElse(Items.AIR);
	}

	@Override
	public void onTick(Minecraft client) {
		if (!(client.player.containerMenu instanceof CraftingMenu menu)) {
			if (made > 0 && report.on()) {
				Toasts.success(name(), made + " Stück hergestellt");
			}
			made = 0;
			told = false;
			return;
		}
		if (most.get() > 0 && made >= most.asInt()) {
			if (close.on()) {
				client.player.closeContainer();
			}
			return;
		}
		if (--wait > 0) {
			return;
		}
		wait = delay.asInt();
		Item wanted = item();
		if (menu.getSlot(0).getItem().is(wanted)) {
			ItemStack result = menu.getSlot(0).getItem();
			int before = Hotbar.countAll(client, wanted);
			Hotbar.click(client, 0, 0, ClickType.QUICK_MOVE);
			made += Math.max(result.getCount(), Hotbar.countAll(client, wanted) - before);
			return;
		}
		var contents = new StackedItemContents();
		client.player.getInventory().fillStackedContents(contents);
		var context = SlotDisplayContext.fromLevel(client.level);
		boolean known = false;
		for (var collection : client.player.getRecipeBook().getCollections()) {
			for (var recipe : collection.getRecipes()) {
				if (recipe.resultItems(context).stream().anyMatch(stack -> stack.is(wanted))) {
					known = true;
					if (recipe.canCraft(contents)) {
						client.gameMode.handlePlaceRecipe(menu.containerId, recipe.id(), true);
						return;
					}
				}
			}
		}
		if (!told) {
			told = true;
			Toasts.error(name(), known ? "Zutaten fehlen" : "Dieses Rezept kennt deine Figur noch nicht");
		}
	}
}

package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class InvCleanerModule extends Module {
	private final BoolSetting stone = bool("stone", "Stein, Erde und Kies", true);
	private final BoolSetting drops = bool("drops", "Verrottetes Fleisch, Augen und Samen", true);
	private final BoolSetting weakTools = bool("weak_tools", "Werkzeug aus Holz und Stein", true);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 3, 1, 20, 1);
	private int wait;

	public InvCleanerModule() {
		super("inv_cleaner", "InvCleaner", Category.PLAYER, "Wirft Müll aus dem Inventar (die Hotbar bleibt).");
	}

	private boolean isJunk(ItemStack stack) {
		// Named or enchanted things are never junk.
		if (stack.isEmpty() || stack.has(DataComponents.CUSTOM_NAME) || stack.isEnchanted()) {
			return false;
		}
		return stone.on() && (stack.is(Items.COBBLESTONE) || stack.is(Items.STONE) || stack.is(Items.DIRT) || stack.is(Items.GRAVEL) || stack.is(Items.SAND)
				|| stack.is(Items.ANDESITE) || stack.is(Items.DIORITE) || stack.is(Items.GRANITE) || stack.is(Items.TUFF) || stack.is(Items.COBBLED_DEEPSLATE)
				|| stack.is(Items.NETHERRACK))
				|| drops.on() && (stack.is(Items.ROTTEN_FLESH) || stack.is(Items.SPIDER_EYE) || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.WHEAT_SEEDS))
				|| weakTools.on() && (stack.is(Items.WOODEN_SWORD) || stack.is(Items.WOODEN_PICKAXE) || stack.is(Items.WOODEN_AXE) || stack.is(Items.WOODEN_SHOVEL)
				|| stack.is(Items.WOODEN_HOE) || stack.is(Items.STONE_SWORD) || stack.is(Items.STONE_PICKAXE) || stack.is(Items.STONE_AXE)
				|| stack.is(Items.STONE_SHOVEL) || stack.is(Items.STONE_HOE));
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || !Hotbar.canSort(client)) {
			return;
		}
		for (int slot = 9; slot < 36; slot++) {
			if (isJunk(client.player.getInventory().getItem(slot))) {
				// Button 1 throws the whole stack.
				Hotbar.click(client, slot, 1, ClickType.THROW);
				wait = delay.asInt();
				return;
			}
		}
	}
}

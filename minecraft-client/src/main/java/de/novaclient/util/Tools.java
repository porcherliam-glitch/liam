package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The best tool for a block. */
public final class Tools {
	private Tools() {
	}

	/** Takes the fastest tool of the whole inventory into the hand. */
	public static void take(Minecraft client, BlockState state) {
		Inventory inventory = client.player.getInventory();
		int selected = inventory.getSelectedSlot();
		int best = selected;
		float speed = value(inventory.getItem(selected), state) + 0.01F;
		for (int slot = 0; slot < 36; slot++) {
			float other = value(inventory.getItem(slot), state);
			if (other > speed && (slot < 9 || Hotbar.canSort(client))) {
				best = slot;
				speed = other;
			}
		}
		if (best == selected) {
			return;
		}
		if (best < 9) {
			Hotbar.select(client, best);
		} else {
			Hotbar.swap(client, best, selected);
		}
	}

	private static float value(ItemStack stack, BlockState state) {
		if (stack.isEmpty()) {
			return 1;
		}
		// A tool that is about to break is no help.
		if (stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < 4) {
			return 0;
		}
		float speed = stack.getDestroySpeed(state);
		return state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state) ? speed * 0.1F : speed;
	}
}

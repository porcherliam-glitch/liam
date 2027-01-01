package de.novaclient.util;

import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eats something for bots and gives the hand back afterwards. */
public final class Meal {
	private int back = -1;
	private int time;

	/** Food without side effects. */
	public static double value(ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (food == null || stack.is(Items.ROTTEN_FLESH) || stack.is(Items.SPIDER_EYE) || stack.is(Items.PUFFERFISH) || stack.is(Items.CHORUS_FRUIT) || stack.is(Items.GOLDEN_APPLE)
				|| stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.CHICKEN)) {
			return 0;
		}
		return food.nutrition();
	}

	/** Starts if hungry. Returns true while eating. */
	public boolean tick(Minecraft client, int hunger) {
		if (back < 0 && client.player.getFoodData().getFoodLevel() > hunger) {
			return false;
		}
		return eat(client, stack -> value(stack) > 0, client.player.getFoodData().getFoodLevel() < 20);
	}

	/** Starts with a golden apple or the like. Returns true while eating. */
	public boolean eat(Minecraft client, Predicate<ItemStack> wanted, boolean start) {
		if (back < 0) {
			int slot = start ? Hotbar.find(client, wanted) : -1;
			if (slot < 0) {
				return false;
			}
			back = client.player.getInventory().getSelectedSlot();
			Hotbar.select(client, slot);
			time = 0;
		}
		time++;
		boolean finished = time > 3 && !client.player.isUsingItem() || time > 60 || !wanted.test(client.player.getMainHandItem()) && !client.player.isUsingItem();
		if (finished) {
			stop(client);
			return false;
		}
		client.options.keyUse.setDown(true);
		if (!client.player.isUsingItem() && time < 3) {
			client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
		}
		return true;
	}

	public boolean isEating() {
		return back >= 0;
	}

	public void stop(Minecraft client) {
		if (back >= 0) {
			client.options.keyUse.setDown(false);
			if (client.player != null) {
				Hotbar.select(client, back);
			}
			back = -1;
		}
	}
}

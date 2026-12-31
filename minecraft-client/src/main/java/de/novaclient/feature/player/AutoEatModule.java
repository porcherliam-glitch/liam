package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public final class AutoEatModule extends Module {
	private final NumberSetting hunger = number("hunger", "Ab Hunger", 14, 1, 19, 1);
	private int previousSlot = -1;

	public AutoEatModule() {
		super("auto_eat", "AutoEat", Category.PLAYER, "Isst von selbst, wenn du Hunger hast.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (previousSlot >= 0) {
			boolean done = client.player.getFoodData().getFoodLevel() > hunger.asInt() || food(client.player.getMainHandItem()) == 0;
			if (done || client.screen != null) {
				stop(client);
			} else {
				client.options.keyUse.setDown(true);
				if (!client.player.isUsingItem()) {
					client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
				}
			}
			return;
		}
		if (client.screen != null || client.options.toggleUse().get() || client.player.isUsingItem()
				|| client.player.getFoodData().getFoodLevel() > hunger.asInt()) {
			return;
		}
		int slot = Items.bestHotbarSlot(client, AutoEatModule::food);
		if (slot >= 0) {
			previousSlot = client.player.getInventory().getSelectedSlot();
			client.player.getInventory().setSelectedSlot(slot);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (previousSlot >= 0 && client.player != null) {
			stop(client);
		}
	}

	private void stop(Minecraft client) {
		client.options.keyUse.setDown(false);
		client.player.getInventory().setSelectedSlot(previousSlot);
		previousSlot = -1;
	}

	private static double food(ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		// Food with side effects (rotten flesh, golden apples, ...) is never eaten automatically.
		if (food == null || stack.is(net.minecraft.world.item.Items.ROTTEN_FLESH) || stack.is(net.minecraft.world.item.Items.SPIDER_EYE)
				|| stack.is(net.minecraft.world.item.Items.PUFFERFISH) || stack.is(net.minecraft.world.item.Items.CHORUS_FRUIT)
				|| stack.is(net.minecraft.world.item.Items.GOLDEN_APPLE) || stack.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE)
				|| stack.is(net.minecraft.world.item.Items.POISONOUS_POTATO) || stack.is(net.minecraft.world.item.Items.CHICKEN)) {
			return 0;
		}
		return food.nutrition();
	}
}

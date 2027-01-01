package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eats golden apples when health gets low. */
public final class AutoGapModule extends Module {
	private final NumberSetting health = number("health", "Ab Leben", 12, 2, 19, 1);
	private final BoolSetting enchanted = bool("enchanted", "Auch verzauberte Äpfel", true);
	private int previousSlot = -1;

	public AutoGapModule() {
		super("auto_gap", "AutoGap", Category.COMBAT, "Isst goldene Äpfel, wenn du wenig Leben hast.");
	}

	private boolean isApple(ItemStack stack) {
		return stack.is(Items.GOLDEN_APPLE) || enchanted.on() && stack.is(Items.ENCHANTED_GOLDEN_APPLE);
	}

	@Override
	public void onTick(Minecraft client) {
		boolean needed = client.screen == null && client.player.getHealth() + client.player.getAbsorptionAmount() <= health.get();
		if (previousSlot >= 0) {
			if (!needed && !client.player.isUsingItem() || !isApple(client.player.getMainHandItem())) {
				stop(client);
				return;
			}
			client.options.keyUse.setDown(true);
			if (!client.player.isUsingItem()) {
				client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
			}
			return;
		}
		int slot = needed && !client.player.isUsingItem() ? Hotbar.find(client, this::isApple) : -1;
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
}

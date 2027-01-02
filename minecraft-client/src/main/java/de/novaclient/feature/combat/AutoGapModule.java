package de.novaclient.feature.combat;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eats golden apples when health gets low. */
public final class AutoGapModule extends Module {
	private final NumberSetting health = number("health", "Ab Leben", 12, 2, 19, 1);
	private final BoolSetting enchanted = bool("enchanted", "Auch verzauberte Äpfel", true);
	private final NumberSetting strong = number("strong", "Verzauberter Apfel zuerst ab Leben", 6, 0, 19, 1);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting effect = bool("effect", "Nicht, solange Regeneration wirkt", true);
	private final NumberSetting pause = number("pause", "Pause danach (Ticks)", 10, 0, 100, 5);
	private int previousSlot = -1;
	private boolean holding;
	private int wait;

	public AutoGapModule() {
		super("auto_gap", "AutoGap", Category.COMBAT, "Isst goldene Äpfel, wenn du wenig Leben hast.");
		strong.showIf(enchanted::on);
	}

	private boolean isApple(ItemStack stack) {
		return stack.is(Items.GOLDEN_APPLE) || enchanted.on() && stack.is(Items.ENCHANTED_GOLDEN_APPLE);
	}

	@Override
	public void onTick(Minecraft client) {
		wait--;
		boolean needed = client.screen == null && client.player.getHealth() + client.player.getAbsorptionAmount() <= health.get()
				&& (previousSlot >= 0 || wait <= 0 && (!fight.on() || Combat.target() != null) && !(effect.on() && client.player.hasEffect(MobEffects.REGENERATION)));
		// An apple in the other hand needs no change at all, as long as the main hand has nothing to use.
		if (previousSlot < 0 && isApple(client.player.getOffhandItem()) && !client.player.getMainHandItem().has(DataComponents.CONSUMABLE)) {
			if (needed || holding && client.player.isUsingItem()) {
				holding = true;
				client.options.keyUse.setDown(true);
				return;
			}
			if (holding) {
				holding = false;
				client.options.keyUse.setDown(false);
				wait = pause.asInt();
			}
			return;
		}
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
		int slot = needed && !client.player.isUsingItem() ? Hotbar.find(client, stack -> isApple(stack) && stack.is(Items.ENCHANTED_GOLDEN_APPLE) == (client.player.getHealth() <= strong.get())) : -1;
		slot = slot < 0 && needed && !client.player.isUsingItem() ? Hotbar.find(client, this::isApple) : slot;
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
		if (holding && client.options != null) {
			client.options.keyUse.setDown(false);
		}
		holding = false;
	}

	private void stop(Minecraft client) {
		client.options.keyUse.setDown(false);
		client.player.getInventory().setSelectedSlot(previousSlot);
		previousSlot = -1;
		wait = pause.asInt();
	}
}

package de.novaclient.feature.combat;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Meal;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/** Throws healing potions at your feet and refills the hotbar. */
public final class AutoPotModule extends Module {
	private final NumberSetting health = number("health", "Ab Leben", 10, 2, 19, 1);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 8, 2, 40, 1);
	private final BoolSetting refill = bool("refill", "Hotbar mit Tränken auffüllen", true);
	private final BoolSetting buffs = bool("buffs", "Auch Stärke, Tempo und Feuerschutz werfen", false);
	private final BoolSetting fight = bool("fight", "Diese nur im Kampf", true);
	private final BoolSetting drink = bool("drink", "Sonst Heiltränke trinken", true);
	private final BoolSetting warn = bool("warn", "Warnen, wenn keine Tränke mehr da sind", true);
	private final Meal bottle = new Meal();
	private boolean warned;
	private int wait;

	public AutoPotModule() {
		super("auto_pot", "AutoPot", Category.COMBAT, "Wirft Heiltränke auf dich, wenn du wenig Leben hast.");
		fight.showIf(buffs::on);
	}

	private static boolean heals(ItemStack stack) {
		return stack.is(Items.SPLASH_POTION) && isHealing(stack);
	}

	private static boolean isHealing(ItemStack stack) {
		for (MobEffectInstance effect : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
			if (effect.is(MobEffects.INSTANT_HEALTH)) {
				return true;
			}
		}
		return false;
	}

	/** Strengthens, and does not work already. */
	private static boolean buffs(Minecraft client, ItemStack stack) {
		if (!stack.is(Items.SPLASH_POTION)) {
			return false;
		}
		for (MobEffectInstance effect : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
			if ((effect.is(MobEffects.STRENGTH) || effect.is(MobEffects.SPEED) || effect.is(MobEffects.FIRE_RESISTANCE) || effect.is(MobEffects.REGENERATION))
					&& !client.player.hasEffect(effect.getEffect())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (bottle.isEating()) {
			bottle.eat(client, stack -> stack.is(Items.POTION) && isHealing(stack), false);
			return;
		}
		if (--wait > 0 || client.screen != null) {
			return;
		}
		int slot = Hotbar.find(client, AutoPotModule::heals);
		if (slot >= 0 && client.player.getHealth() <= health.get()) {
			Hotbar.useLooking(client, slot, client.player.getYRot(), 88);
			wait = delay.asInt();
		} else if (slot < 0 && drink.on() && client.player.getHealth() <= health.get() && bottle.eat(client, stack -> stack.is(Items.POTION) && isHealing(stack), true)) {
			wait = delay.asInt();
		} else if (buffs.on() && (!fight.on() || Combat.target() != null) && (slot = Hotbar.find(client, stack -> buffs(client, stack))) >= 0) {
			Hotbar.useLooking(client, slot, client.player.getYRot(), 88);
			wait = delay.asInt();
		} else if (refill.on() && Hotbar.canSort(client)) {
			refill(client);
		}
		boolean empty = Hotbar.findAnywhere(client, stack -> (stack.is(Items.SPLASH_POTION) || stack.is(Items.POTION)) && isHealing(stack)) < 0;
		if (warn.on() && empty && !warned && client.player.getHealth() <= health.get()) {
			Toasts.error(name(), "Keine Heiltränke mehr");
		}
		warned = empty && (warned || client.player.getHealth() <= health.get());
	}

	private void refill(Minecraft client) {
		Inventory inventory = client.player.getInventory();
		for (int empty = 0; empty < 9; empty++) {
			if (!inventory.getItem(empty).isEmpty()) {
				continue;
			}
			for (int from = 9; from < 36; from++) {
				if (heals(inventory.getItem(from))) {
					Hotbar.click(client, from, empty, ClickType.SWAP);
					wait = 3;
					return;
				}
			}
			return;
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		bottle.stop(client);
	}
}

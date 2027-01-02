package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

/**
 * Keeps a totem in the hand and takes the weapon only when an opponent is close. The server needs a moment to
 * notice the weapon, so changing exactly at the hit would only give the damage of a bare hand.
 */
public final class TotemHitModule extends TargetingModule {
	private final NumberSetting range = number("range", "Schwert nehmen ab Entfernung", 4.5, 3, 8, 0.5);
	private final NumberSetting hold = number("hold", "Nach dem Treffer Totem halten (Ticks)", 4, 1, 20, 1);
	private final NumberSetting low = number("low", "Unter Leben immer Totem halten", 0, 0, 19, 1);
	private int totemTicks;

	public TotemHitModule() {
		super("totem_hit", "Totem Hit", Category.COMBAT, "Totem in der Hand, das Schwert kommt nur für den Treffer.");
	}

	/** Called for every hit. */
	public void onAttack() {
		if (isEnabled()) {
			totemTicks = hold.asInt() + 1;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		int totem = Hotbar.find(client, stack -> stack.is(Items.TOTEM_OF_UNDYING));
		if (client.screen != null || totem < 0) {
			return;
		}
		totemTicks--;
		boolean fight = totemTicks <= 0 && client.player.getHealth() + client.player.getAbsorptionAmount() > low.get() && pick(client, range.get(), false) != null;
		if (!fight) {
			if (client.player.getMainHandItem().has(DataComponents.WEAPON)) {
				Hotbar.select(client, totem);
			}
			return;
		}
		if (client.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
			int weapon = Hotbar.find(client, stack -> stack.is(ItemTags.SWORDS));
			weapon = weapon < 0 ? Hotbar.find(client, stack -> stack.has(DataComponents.WEAPON)) : weapon;
			if (weapon >= 0) {
				Hotbar.select(client, weapon);
			}
		}
	}
}

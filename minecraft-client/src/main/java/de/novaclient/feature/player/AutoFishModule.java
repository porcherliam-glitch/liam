package de.novaclient.feature.player;

import de.novaclient.mixin.FishingHookAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoFishModule extends Module {
	private final NumberSetting pause = number("pause", "Pause bis zum Auswerfen (Ticks)", 15, 5, 60, 5);
	private final NumberSetting reaction = number("reaction", "Reaktion nach dem Biss (Ticks)", 3, 1, 15, 1);
	private final BoolSetting select = bool("select", "Angel von selbst in die Hand nehmen", false);
	private final BoolSetting careful = bool("careful", "Aufhören, bevor die Angel kaputtgeht", true);
	private final BoolSetting hit = bool("hit", "Gefangenes zählen und melden", false);
	private int caught;
	private int wait;
	private int bite;

	public AutoFishModule() {
		super("auto_fish", "Auto Fish", Category.PLAYER, "Zieht Fische heraus und wirft die Angel neu aus.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		ItemStack rod = client.player.getMainHandItem();
		if (!rod.is(Items.FISHING_ROD)) {
			int slot = select.on() ? Hotbar.find(client, this::isGood) : -1;
			if (slot >= 0) {
				Hotbar.select(client, slot);
			}
			return;
		}
		if (!isGood(rod)) {
			int slot = Hotbar.find(client, this::isGood);
			if (slot >= 0) {
				Hotbar.select(client, slot);
			} else {
				Toasts.error(name(), "Die Angel ist fast kaputt");
				setEnabled(false);
			}
			return;
		}
		FishingHook hook = client.player.fishing;
		if (hook == null) {
			bite = 0;
			if (--wait == 0) {
				use(client);
			} else if (wait < -60) {
				wait = pause.asInt();
			}
			return;
		}
		if (((FishingHookAccessor) hook).nova$biting() && ++bite == reaction.asInt()) {
			use(client);
			caught++;
			if (hit.on()) {
				Toasts.success(name(), caught + " gefangen");
			}
			wait = pause.asInt();
		}
	}

	private boolean isGood(ItemStack stack) {
		return stack.is(Items.FISHING_ROD) && (!careful.on() || stack.getMaxDamage() - stack.getDamageValue() > 3);
	}

	private static void use(Minecraft client) {
		client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
		client.player.swing(InteractionHand.MAIN_HAND);
	}
}

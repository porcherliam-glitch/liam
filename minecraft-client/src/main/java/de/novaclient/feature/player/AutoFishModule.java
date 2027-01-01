package de.novaclient.feature.player;

import de.novaclient.mixin.FishingHookAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;

public final class AutoFishModule extends Module {
	private final NumberSetting pause = number("pause", "Pause bis zum Auswerfen (Ticks)", 15, 5, 60, 5);
	private int wait;
	private int bite;

	public AutoFishModule() {
		super("auto_fish", "Auto Fish", Category.PLAYER, "Zieht Fische heraus und wirft die Angel neu aus.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!client.player.getMainHandItem().is(Items.FISHING_ROD) || client.screen != null) {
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
		if (((FishingHookAccessor) hook).nova$biting() && ++bite == 3) {
			use(client);
			wait = pause.asInt();
		}
	}

	private static void use(Minecraft client) {
		client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
		client.player.swing(InteractionHand.MAIN_HAND);
	}
}

package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoShieldModule extends TargetingModule {
	private final NumberSetting range = number("range", "Ab Entfernung", 4, 2, 8, 0.5);
	private final BoolSetting onlySwinging = bool("only_swinging", "Nur wenn der Gegner zuschlägt", false);
	private boolean holding;
	private int release;

	public AutoShieldModule() {
		super("auto_shield", "Auto Shield", Category.COMBAT, "Hebt den Schild, wenn ein Gegner nah ist.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		stop(client);
	}

	private void stop(Minecraft client) {
		if (holding) {
			client.options.keyUse.setDown(false);
			holding = false;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		boolean shield = client.player.getOffhandItem().is(Items.SHIELD) || client.player.getMainHandItem().is(Items.SHIELD);
		LivingEntity target = shield && client.screen == null ? Targets.nearest(client, range.get(), false, this::isTarget) : null;
		boolean danger = target != null && !client.player.getCooldowns().isOnCooldown(new ItemStack(Items.SHIELD)) && !client.options.keyAttack.isDown()
				&& (!onlySwinging.on() || target.swinging);
		if (danger) {
			release = 6;
			holding = true;
			client.options.keyUse.setDown(true);
		} else if (holding && --release <= 0) {
			stop(client);
		}
	}
}

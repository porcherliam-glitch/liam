package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class AutoBowModule extends TargetingModule {
	private final boolean trident;
	private final NumberSetting ticks;
	private final BoolSetting aim = bool("aim", "Auf Gegner zielen", false);
	private final NumberSetting range = number("range", "Reichweite beim Zielen", 40, 10, 80, 5);

	public AutoBowModule(boolean trident) {
		super(trident ? "trident_assist" : "auto_bow", trident ? "Trident Assist" : "Auto Bow", Category.COMBAT,
				trident ? "Wirft den Dreizack, sobald er bereit ist, und zielt auf Wunsch." : "Schießt den Bogen ab, sobald er gespannt ist, und zielt auf Wunsch.");
		this.trident = trident;
		ticks = number("ticks", trident ? "Ausholen (Ticks)" : "Spannen (Ticks)", trident ? 10 : 20, trident ? 10 : 3, 25, 1);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!player.isUsingItem() || !(trident ? player.getUseItem().is(Items.TRIDENT) : player.getUseItem().getItem() instanceof BowItem)) {
			return;
		}
		if (aim.on()) {
			LivingEntity target = Targets.nearest(client, range.get(), false, this::isTarget);
			if (target != null) {
				aim(player, target);
			}
		}
		if (player.getTicksUsingItem() >= ticks.asInt()) {
			client.gameMode.releaseUsingItem(player);
		}
	}

	/** Leads the target and holds higher the further it is away. */
	private void aim(LocalPlayer player, LivingEntity target) {
		double speed = trident ? 2.5 : 3.0 * Math.max(0.2, BowItem.getPowerForTime(ticks.asInt()));
		Vec3 eyes = player.getEyePosition();
		double flight = eyes.distanceTo(target.getEyePosition()) / speed;
		Vec3 spot = target.position().add(0, target.getBbHeight() * 0.7, 0).add(target.getDeltaMovement().multiply(1, 0, 1).scale(flight));
		double dx = spot.x - eyes.x;
		double dz = spot.z - eyes.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		double dy = spot.y - eyes.y + 0.025 * flight * flight;
		player.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
		player.setXRot((float) -Math.toDegrees(Math.atan2(dy, flat)));
	}
}

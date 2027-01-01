package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.ElytraSwap;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

/** Dives on an opponent: takes the elytra off above them, hits with the mace and glides on. */
public final class ElytraMaceModule extends TargetingModule {
	private final NumberSetting height = number("height", "Ab Höhe über dem Gegner", 6, 3, 30, 1);
	private final NumberSetting radius = number("radius", "Genauigkeit (Blöcke)", 2.5, 1, 6, 0.5);
	private boolean diving;
	private int back = -1;

	public ElytraMaceModule() {
		super("elytra_mace", "Elytra Mace", Category.COMBAT, "Aus dem Gleitflug auf Gegner stürzen und mit dem Streitkolben treffen.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (client.screen != null) {
			return;
		}
		if (diving) {
			dive(client, player);
			return;
		}
		if (!player.isFallFlying() || Hotbar.find(client, stack -> stack.is(Items.MACE)) < 0) {
			return;
		}
		LivingEntity target = Targets.nearest(client, 60, true, this::isTarget);
		if (target == null || player.getY() - target.getY() < height.get()) {
			return;
		}
		double dx = target.getX() - player.getX() - player.getDeltaMovement().x * 2;
		double dz = target.getZ() - player.getZ() - player.getDeltaMovement().z * 2;
		if (dx * dx + dz * dz < radius.get() * radius.get() && ElytraSwap.toggle(client)) {
			diving = true;
			player.stopFallFlying();
			back = player.getInventory().getSelectedSlot();
			player.setDeltaMovement(dx * 0.1, Math.min(player.getDeltaMovement().y, -0.5), dz * 0.1);
		}
	}

	private void dive(Minecraft client, LocalPlayer player) {
		LivingEntity target = Targets.nearest(client, 30, true, this::isTarget);
		if (target != null && !player.onGround()) {
			Hotbar.select(client, Math.max(0, Hotbar.find(client, stack -> stack.is(Items.MACE))));
			// Steer onto the opponent while falling.
			double dx = target.getX() - player.getX();
			double dz = target.getZ() - player.getZ();
			player.setDeltaMovement(Mth.clamp(dx * 0.25, -0.4, 0.4), player.getDeltaMovement().y, Mth.clamp(dz * 0.25, -0.4, 0.4));
			if (Targets.reachDistance(player, target) > 3 || player.fallDistance < 1.5) {
				return;
			}
			float[] rotation = Targets.rotationTo(player, target);
			Rotations.send(player, rotation[0], rotation[1]);
			Targets.attack(client, target);
		}
		diving = false;
		Hotbar.select(client, back);
		ElytraSwap.toggle(client);
	}
}

package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.ElytraSwap;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Dives on an opponent: takes the elytra off above them, hits with the mace and glides on. */
public final class ElytraMaceModule extends TargetingModule {
	private final NumberSetting height = number("height", "Ab Höhe über dem Gegner", 6, 3, 30, 1);
	private final NumberSetting radius = number("radius", "Genauigkeit (Blöcke)", 2.5, 1, 6, 0.5);
	private final NumberSetting lead = number("lead", "Bewegung des Gegners vorausberechnen (Ticks)", 6, 0, 20, 1);
	private final BoolSetting rocket = bool("rocket", "Danach mit Rakete wieder hoch", true);
	private boolean diving;
	private int rising;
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
		if (rising > 0) {
			rising--;
			if (player.isFallFlying()) {
				int slot = Hotbar.find(client, stack -> stack.is(Items.FIREWORK_ROCKET));
				if (slot >= 0) {
					player.setXRot(-55);
					Hotbar.with(client, slot, () -> client.gameMode.useItem(player, InteractionHand.MAIN_HAND));
				}
				rising = 0;
			} else if (player.onGround()) {
				player.jumpFromGround();
			} else if (player.tryToStartFallFlying()) {
				player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
			}
			return;
		}
		if (!player.isFallFlying() || Hotbar.find(client, stack -> stack.is(Items.MACE)) < 0) {
			return;
		}
		LivingEntity target = pick(client, 60, true);
		if (target == null || player.getY() - target.getY() < height.get()) {
			return;
		}
		Vec3 soon = Targets.later(target, lead.get());
		double dx = soon.x - player.getX() - player.getDeltaMovement().x * 2;
		double dz = soon.z - player.getZ() - player.getDeltaMovement().z * 2;
		if (dx * dx + dz * dz < radius.get() * radius.get() && ElytraSwap.toggle(client)) {
			diving = true;
			player.stopFallFlying();
			back = player.getInventory().getSelectedSlot();
			player.setDeltaMovement(dx * 0.1, Math.min(player.getDeltaMovement().y, -0.5), dz * 0.1);
		}
	}

	private void dive(Minecraft client, LocalPlayer player) {
		LivingEntity target = pick(client, 30, true);
		if (target != null && !player.onGround()) {
			Hotbar.select(client, Math.max(0, Hotbar.find(client, stack -> stack.is(Items.MACE))));
			// Steer onto the opponent while falling.
			Vec3 soon = Targets.later(target, 2);
			double dx = soon.x - player.getX();
			double dz = soon.z - player.getZ();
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
		rising = rocket.on() ? 25 : 0;
	}
}

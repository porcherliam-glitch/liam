package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Every hit from the ground becomes a critical one. */
public final class CriticalsModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Unsichtbar", "Kleiner Sprung");

	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 5, 100, 5);
	private final BoolSetting loaded = bool("loaded", "Nur wenn der Schlag voll geladen ist", true);
	private final BoolSetting weapon = bool("weapon", "Nur mit Waffe", false);
	private final NumberSetting jump = number("jump", "Höhe des Sprungs", 0.25, 0.1, 0.42, 0.01);

	private Entity waiting;
	private int since;
	private boolean passing;

	public CriticalsModule() {
		super("criticals", "Criticals", Category.COMBAT, "Jeder Treffer wird ein kritischer Treffer.");
		jump.showIf(() -> type.index() == 1);
	}

	private boolean isPossible(Minecraft client, Entity target) {
		LocalPlayer player = client.player;
		return target instanceof LivingEntity && player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger() && !player.hasEffect(MobEffects.BLINDNESS)
				&& !(loaded.on() && player.getAttackStrengthScale(0.5F) < 0.9F) && !(weapon.on() && !player.getMainHandItem().has(DataComponents.WEAPON));
	}

	/** With the small jump the hit follows while you fall, only then it is critical. Returns true if it must wait. */
	public boolean delays(Minecraft client, Entity target) {
		if (passing || !isEnabled() || type.index() == 0) {
			return false;
		}
		if (waiting != null) {
			return true;
		}
		if (!isPossible(client, target) || ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			return false;
		}
		LocalPlayer player = client.player;
		player.setDeltaMovement(player.getDeltaMovement().x, jump.get(), player.getDeltaMovement().z);
		waiting = target;
		since = 0;
		return true;
	}

	@Override
	public void onTick(Minecraft client) {
		if (waiting == null) {
			return;
		}
		LocalPlayer player = client.player;
		if (++since > 14 || !waiting.isAlive() || Targets.reachDistance(player, waiting) > player.entityInteractionRange() + 1) {
			waiting = null;
			return;
		}
		if (player.getDeltaMovement().y < 0 && player.fallDistance > 0 && !player.onGround()) {
			Entity target = waiting;
			waiting = null;
			if (player.isSprinting()) {
				player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
				player.setSprinting(false);
			}
			passing = true;
			Targets.attack(client, target);
			passing = false;
		}
	}

	/** Called right before the attack is sent. */
	public void beforeAttack(Minecraft client, Entity target) {
		LocalPlayer player = client.player;
		if (!isEnabled() || type.index() != 0 || !isPossible(client, target) || ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			return;
		}
		// Sprinting hits are never critical.
		if (player.isSprinting()) {
			player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
			player.setSprinting(false);
		}
		// The server thinks you are falling for a moment.
		Vec3 at = player.position();
		player.connection.send(new ServerboundMovePlayerPacket.Pos(at.add(0, 0.0625, 0), false, player.horizontalCollision));
		player.connection.send(new ServerboundMovePlayerPacket.Pos(at, false, player.horizontalCollision));
	}
}

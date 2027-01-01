package de.novaclient.feature.combat;

import de.novaclient.Modules;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class AuraModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 3.0, 2.0, 4.5, 0.1);
	private final NumberSetting wallRange = number("wall_range", "Reichweite durch Wände", 0, 0, 4.5, 0.1);
	private final NumberSetting charge = number("charge", "Zuschlagen bei Ladung (%)", 100, 20, 100, 5);
	private final NumberSetting jitter = number("jitter", "Zufällige Pause (Ticks)", 0, 0, 6, 1);
	private final BoolSetting criticals = bool("criticals", "Im Sprung auf kritischen Treffer warten", true);
	private final BoolSetting breakShield = bool("break_shield", "Axt nehmen, wenn er blockt", true);
	private final BoolSetting onlyWeapon = bool("only_weapon", "Nur mit Waffe", false);
	private final BoolSetting onlyClick = bool("only_click", "Nur solange du Linksklick hältst", false);
	private final ModeSetting turn;
	private final NumberSetting turnSpeed;
	private final ModeSetting point;
	private int wait;
	private int axeBack = -1;

	public AuraModule() {
		super("aura", "Kill Aura", Category.COMBAT, "Greift Gegner in deiner Nähe von selbst an.");
		heading("Zielen");
		turn = mode("turn_mode", "Drehen", "Weiche Kamera", "Nur für den Server", "Gar nicht");
		turnSpeed = number("turn_speed", "Kamera-Tempo", 45, 5, 100, 5);
		turnSpeed.showIf(() -> turn.index() == 0);
		point = mode("point", "Zielen auf", AimPoint.NAMES);
		point.showIf(() -> turn.index() != 2);
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		if (axeBack >= 0 && client.player != null) {
			Hotbar.select(client, axeBack);
		}
		axeBack = -1;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		wait--;
		if (client.screen != null || player.isUsingItem() || player.isSpectator() || onlyWeapon.on() && !player.getMainHandItem().has(DataComponents.WEAPON)
				|| onlyClick.on() && !client.options.keyAttack.isDown()) {
			return;
		}
		LivingEntity target = pick(client, range.get(), false);
		if (target == null && wallRange.get() > 0) {
			target = pick(client, wallRange.get(), true);
		}
		shield(client, target);
		if (target == null) {
			return;
		}
		Combat.fight(target);
		Aim.Point place = AimPoint.of(target, point.index(), 0);
		// Another module may decide how to turn.
		boolean custom = Modules.CUSTOM_ROTATIONS.isEnabled() && turn.index() != 2;
		boolean aimed = true;
		if (custom || turn.index() == 1) {
			float[] rotation = Aim.angles(player.getEyePosition(), place.at(1));
			aimed = Modules.CUSTOM_ROTATIONS.turn(player, rotation[0], rotation[1]);
		} else if (turn.index() == 0) {
			Aim.at(Aim.FIGHT, place, turnSpeed.asFloat());
			// With a visible camera the hit comes when the crosshair is there.
			aimed = client.hitResult instanceof EntityHitResult hit && hit.getEntity() == target || Aim.angleTo(player, place.at(1)) <= 14;
		}
		// Falling hits are stronger; on the ground there is nothing to wait for.
		boolean rising = criticals.on() && !player.onGround() && player.getDeltaMovement().y > -0.02 && !player.isInWater() && !player.onClimbable() && !player.getAbilities().flying;
		if (wait > 0 || rising || player.getAttackStrengthScale(0.5F) * 100 < charge.get()) {
			return;
		}
		if (!aimed) {
			return;
		}
		Targets.attack(client, target);
		wait = jitter.asInt() > 0 ? player.getRandom().nextInt(jitter.asInt() + 1) : 0;
	}

	private void shield(Minecraft client, LivingEntity target) {
		boolean blocking = breakShield.on() && target instanceof Player player && player.isBlocking();
		if (blocking && axeBack < 0) {
			int axe = Hotbar.find(client, stack -> stack.is(ItemTags.AXES));
			if (axe >= 0 && axe != client.player.getInventory().getSelectedSlot()) {
				axeBack = client.player.getInventory().getSelectedSlot();
				Hotbar.select(client, axe);
			}
		} else if (!blocking && axeBack >= 0) {
			Hotbar.select(client, axeBack);
			axeBack = -1;
		}
	}
}

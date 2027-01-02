package de.novaclient.feature.combat;

import de.novaclient.Modules;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.ServerClock;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
	private final BoolSetting switching = bool("switching", "Mehrere Gegner abwechselnd treffen", false);
	private final BoolSetting weapon = bool("weapon", "Beste Waffe von selbst nehmen", false);
	private final BoolSetting menus = bool("menus", "Auch bei offenem Inventar", false);
	private final BoolSetting sync = bool("sync", "Bei Server-Lag langsamer zuschlagen (TPS)", true);
	private final ModeSetting turn;
	private final NumberSetting turnSpeed;
	private final NumberSetting before;
	private final NumberSetting lead;
	private final ModeSetting point;
	private int wait;
	private int axeBack = -1;
	private LivingEntity lastHit;
	private int sinceHit = 100;

	public AuraModule() {
		super("aura", "Kill Aura", Category.COMBAT, "Greift Gegner in deiner Nähe von selbst an.");
		heading("Zielen");
		turn = mode("turn_mode", "Drehen", "Weiche Kamera", "Nur für den Server", "Gar nicht");
		turnSpeed = number("turn_speed", "Kamera-Tempo", 45, 5, 100, 5);
		turnSpeed.showIf(() -> turn.index() == 0);
		before = number("before", "Schon vorher zielen (Blöcke)", 2, 0, 6, 0.5);
		before.showIf(() -> turn.index() == 0);
		lead = number("lead", "Bewegung vorausberechnen (Ticks)", 0.5, 0, 4, 0.5);
		lead.showIf(() -> turn.index() != 2);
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
		sinceHit++;
		boolean menu = client.screen != null && !(menus.on() && client.screen instanceof AbstractContainerScreen<?>);
		if (menu || player.isUsingItem() || player.isSpectator() || onlyWeapon.on() && !player.getMainHandItem().has(DataComponents.WEAPON)
				|| onlyClick.on() && !client.options.keyAttack.isDown()) {
			return;
		}
		LivingEntity target = switching.on() && lastHit != null ? pickOther(client, range.get(), false, lastHit) : pick(client, range.get(), false);
		if (target == null) {
			// On the server he may be here already, even if the picture is still on its way.
			LivingEntity near = pick(client, range.get() + 1.2, false);
			target = near != null && Targets.trueReach(player, near) <= range.get() ? near : null;
		}
		if (target == null && wallRange.get() > 0) {
			target = pick(client, wallRange.get(), true);
		}
		shield(client, target);
		if (target == null) {
			// Whoever is about to come into reach is aimed at already, so that the first hit is yours.
			LivingEntity next = turn.index() == 0 && before.get() > 0 && !Modules.CUSTOM_ROTATIONS.isEnabled() ? pick(client, range.get() + before.get(), false) : null;
			if (next != null) {
				Aim.at(Aim.FIGHT, AimPoint.of(next, point.index(), lead.get()), turnSpeed.asFloat());
			}
			return;
		}
		Combat.fight(target);
		Aim.Point place = AimPoint.of(target, point.index(), lead.get());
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
		// Thrown into the air by a hit is no jump: hit back at once.
		boolean rising = criticals.on() && player.hurtTime == 0 && !player.onGround() && player.getDeltaMovement().y > -0.02 && !player.isInWater() && !player.onClimbable() && !player.getAbilities().flying;
		if (weapon.on() && axeBack < 0) {
			int slot = Modules.AUTO_WEAPON.best(client, target);
			if (slot >= 0 && slot != player.getInventory().getSelectedSlot()) {
				Hotbar.select(client, slot);
				return;
			}
		}
		if (wait > 0 || rising || player.getAttackStrengthScale(0.5F) * 100 < charge.get()) {
			return;
		}
		// A slow server also charges the weapon slowly; hitting too early would do less damage.
		if (sync.on() && ServerClock.tps() < 19 && sinceHit * ServerClock.tps() / 20 < player.getCurrentItemAttackStrengthDelay() * charge.get() / 100) {
			return;
		}
		// The chosen one may be a little further away than the reach, which is only for aiming.
		if (!aimed || Math.min(Targets.trueReach(player, target), Targets.reachDistance(player, target)) > Math.max(range.get(), wallRange.get())) {
			return;
		}
		Targets.attack(client, target);
		lastHit = target;
		sinceHit = 0;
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

package de.novaclient.feature.combat;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.util.Aim;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Keeps the crosshair on one opponent until the fight is over. */
public final class AimLockModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 8, 3, 48, 1);
	private final NumberSetting angle = number("angle", "Winkel beim Auswählen", 60, 10, 180, 5);
	private final NumberSetting speed = number("speed", "Kamera-Tempo", 60, 5, 100, 5);
	private final ModeSetting point = mode("point", "Zielen auf", AimPoint.NAMES);
	private final NumberSetting lead = number("lead", "Vorhalten (Ticks)", 0, 0, 20, 1);
	private final BoolSetting walls = bool("walls", "Auch hinter Wänden festhalten", false);
	private final BoolSetting release = bool("release", "Loslassen, wenn du die Maus stark bewegst", true);
	private final BoolSetting mark = bool("mark", "Ziel markieren", true);
	private final ThemedColor color = themedColor();
	private LivingEntity locked;
	private int pause;

	public AimLockModule() {
		super("aim_lock", "Aim Lock", Category.COMBAT, "Hält dein Fadenkreuz fest und ruckelfrei auf einem Gegner.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		locked = null;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		pause--;
		if (release.on() && locked != null && Aim.hand() > 620) {
			locked = null;
			forget();
			pause = 12;
		}
		if (pause > 0) {
			return;
		}
		if (locked != null && (!walls.on() && !client.player.hasLineOfSight(locked) && client.player.tickCount % 10 == 0 || !locked.isAlive() || locked.isRemoved() || Targets.reachDistance(client.player, locked) > range.get() + 2)) {
			locked = null;
			forget();
		}
		if (locked == null) {
			LivingEntity next = pick(client, range.get(), walls.on());
			if (next == null || Aim.angleTo(client.player, next.getBoundingBox().getCenter()) > angle.get()) {
				forget();
				return;
			}
			locked = next;
		}
		Combat.fight(locked);
		Aim.at(Aim.FIGHT, AimPoint.of(locked, point.index(), lead.get()), speed.asFloat());
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (mark.on() && locked != null) {
			Vec3 at = locked.getPosition(partialTick).add(0, locked.getBbHeight() * 0.55, 0);
			canvas.throughWalls(true);
			canvas.billboard(Shape.BRACKETS, at.x, at.y, at.z, locked.getBbHeight() * 0.45F + 0.2F, AnimationManager.time() * 0.7F, color.argb(), 0.2F, 0, 0, 0);
			Vec3 above = locked.getPosition(partialTick).add(0, locked.getBbHeight() + 0.55, 0);
			canvas.label(above, locked.getName().getString(), Math.round(locked.getHealth()) + " Leben  ·  " + Math.round(Targets.reachDistance(client.player, locked)) + " m", color.argb());
		}
	}
}

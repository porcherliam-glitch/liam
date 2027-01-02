package de.novaclient.feature.combat;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Throws an ender pearl so that it lands at your opponent. */
public final class AggroPearlModule extends OneShotModule implements WorldEffect {
	private final NumberSetting range = number("range", "Höchste Entfernung", 45, 10, 70, 5);

	private final ModeSetting place = mode("place", "Landen", "Genau beim Gegner", "Kurz davor", "Hinter ihm");
	private final NumberSetting lead = number("lead", "Vorhalten (Ticks)", 10, 0, 40, 1);
	private final BoolSetting show = bool("show", "Landeplatz zeigen", true);
	private final BoolSetting walls = bool("walls", "Auch hinter Wänden", true);

	private final ThemedColor color = themedColor();
	private Vec3 landing;
	private float thrown = -100;

	public AggroPearlModule() {
		super("aggro_pearl", "Auto Aggro Pearl", Category.COMBAT, "Eigene Taste: wirft eine Enderperle genau zum nächsten Spieler.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.ENDER_PEARL));
		if (slot < 0) {
			return fail("Keine Enderperle in der Hotbar");
		}
		LivingEntity target = Targets.nearest(client, range.get(), walls.on(), entity -> Targets.matches(entity, true, true, false));
		if (target == null) {
			return fail("Kein Gegner in Reichweite");
		}
		Vec3 goal = Targets.later(target, lead.get());
		Vec3 way = goal.subtract(client.player.position()).multiply(1, 0, 1);
		if (place.index() > 0 && way.length() > 4) {
			goal = goal.add(way.normalize().scale(place.index() == 1 ? -2.5 : 2.5));
		}
		float[] rotation = Rotations.toThrow(client.player, goal, 1.5, 0.03);
		if (rotation == null) {
			return fail("Zu weit weg");
		}
		landing = goal;
		thrown = AnimationManager.time();
		Hotbar.useLooking(client, slot, rotation[0], rotation[1]);
		return false;
	}

	@Override
	public boolean drawsWhileOff() {
		return true;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float age = (AnimationManager.time() - thrown) / 1.6F;
		if (!show.on() || landing == null || age >= 1) {
			return;
		}
		float fade = Mth.clamp((1 - age) * 3, 0, 1);
		canvas.ground(Shape.RUNE, landing.x, landing.y + 0.05, landing.z, 1.3F, 0, Colors.fade(color.argb(), fade), 1, 0, 0, AnimationManager.time() * 2);
		canvas.beam(landing.x, landing.y, landing.z, 0.35F, 5, Colors.fade(color.argb(), fade * 0.7F), AnimationManager.time());
	}
}

package de.novaclient.feature.rage;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Ballistics;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;

/** Arrows one after the other, aimed for you, while your camera stays free. */
public final class BowRageModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 45, 8, 100, 1);
	private final NumberSetting ticks = number("ticks", "Mindestens spannen (Ticks)", 4, 3, 20, 1);
	private final NumberSetting strength = number("strength", "Kraft für die Entfernung (%)", 170, 100, 400, 10);
	private final ModeSetting when = mode("when", "Wann", "Rechtsklick halten", "Immer mit Bogen in der Hand");
	private final NumberSetting chance = number("lead", "Vorhalten (%)", 100, 0, 200, 10);
	private final BoolSetting walls = bool("walls", "Auch auf Gegner hinter Wänden", false);
	private final BoolSetting show = bool("show", "Zielpunkt und Flugbahn zeigen", true);
	private final ThemedColor color = themedColor();
	private Vec3 aimed;
	private float shotAt = -100;
	private boolean holding;

	public BowRageModule() {
		super("bow_rage", "Bow Rage", Category.RAGE, "Schießt Pfeile in Serie und trifft von selbst (Fast Bow mit Silent Aim).");
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		if (holding && client.options != null) {
			client.options.keyUse.setDown(false);
		}
		holding = false;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean bow = player.getMainHandItem().getItem() instanceof BowItem;
		if (client.screen != null || !bow || when.index() == 0 && !client.options.keyUse.isDown()) {
			if (holding) {
				client.options.keyUse.setDown(false);
				holding = false;
			}
			return;
		}
		LivingEntity target = pick(client, range.get(), walls.on());
		if (target == null) {
			return;
		}
		Combat.fight(target);
		if (when.index() == 1) {
			client.options.keyUse.setDown(true);
			holding = true;
		}
		if (!player.isUsingItem()) {
			client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
			return;
		}
		double power = 3.0 * BowItem.getPowerForTime(player.getTicksUsingItem());
		// Just as much power as the distance needs: near ones get many arrows, far ones get strong ones.
		double needed = Math.min(2.95, Math.sqrt(0.05 * player.distanceTo(target)) * strength.get() / 100);
		if (player.getTicksUsingItem() < ticks.asInt() || power < needed) {
			return;
		}
		// Other players hardly report their speed, so it is measured.
		Vec3 movement = Targets.movement(target).multiply(chance.get() / 100, 0, chance.get() / 100);
		Vec3 spot = Ballistics.lead(player.getEyePosition(), target.getBoundingBox().getCenter(), movement, power, 0.05);
		float[] rotation = Rotations.toThrow(player, spot, power, 0.05);
		if (rotation == null) {
			return;
		}
		aimed = spot;
		shotAt = AnimationManager.time();
		Rotations.send(player, rotation[0], rotation[1]);
		client.gameMode.releaseUsingItem(player);
		client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float fade = 1 - (AnimationManager.time() - shotAt) / 1.2F;
		if (!show.on() || aimed == null || fade <= 0) {
			return;
		}
		canvas.throughWalls(true);
		canvas.billboard(Shape.RING, aimed.x, aimed.y, aimed.z, 0.30F + 0.5F * (1 - fade), 0, Colors.fade(color.argb(), fade), 1, 0.84F, 0.07F, 0);
		canvas.billboard(Shape.SPARK, aimed.x, aimed.y, aimed.z, 0.28F, 0, Colors.fade(0xFFFFFFFF, fade), 1, 0, 0, 0);
		Vec3 from = client.player.getEyePosition(partialTick).add(0, -0.25, 0);
		double high = Math.min(3, from.distanceTo(aimed) * 0.05);
		List<Vec3> way = new ArrayList<>();
		for (int i = 0; i <= 20; i++) {
			double share = i / 20.0;
			way.add(from.lerp(aimed, share).add(0, Math.sin(share * Math.PI) * high, 0));
		}
		Marks.path(canvas, way, 0, 0.03F, color.argb(), fade * 0.8F);
	}
}

package de.novaclient.feature.rage;

import java.util.Locale;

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
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Falling onto somebody who blocks: the axe breaks the shield and the mace follows before the shield is up again. */
public final class StunSlamModule extends TargetingModule implements WorldEffect {
	private final ModeSetting trigger = mode("trigger", "Auslösen", "Von selbst beim Fallen", "Mit deinem Linksklick");
	private final NumberSetting range = number("range", "Reichweite", 3, 2, 6, 0.1);
	private final NumberSetting height = number("height", "Ab Fallhöhe", 1.5, 1.5, 20, 0.5);
	private final NumberSetting gap = number("gap", "Pause zwischen Axt und Streitkolben (Ticks)", 0, 0, 3, 1);
	private final BoolSetting always = bool("always", "Ohne Schild nur mit dem Streitkolben", true);
	private final BoolSetting silent = bool("silent", "Silent Aim (Kamera bleibt frei)", true);
	private final BoolSetting steer = bool("steer", "Im Fallen zum Gegner lenken", true);
	private final BoolSetting back = bool("back", "Danach altes Item in die Hand", true);
	private final BoolSetting show = bool("show", "Ziel und Einschlag zeigen", true);
	private final ThemedColor color = themedColor();
	private LivingEntity hunted;
	private Vec3 place;
	private float placeAt = -100;
	private LivingEntity stunned;
	private int wait = -1;
	private int before = -1;
	private int pause;
	private int slams;

	public StunSlamModule() {
		super("stun_slam", "Auto Stun Slam", Category.RAGE, "Im Fallen: Axt bricht den Schild, sofort danach schlägt der Streitkolben ein.");
	}

	/** For the test. */
	public int slams() {
		return slams;
	}

	@Override
	protected void onEnable(Minecraft client) {
		stunned = null;
		wait = -1;
		before = -1;
		slams = 0;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		pause--;
		if (stunned != null) {
			if (wait-- <= 0) {
				slam(client, stunned);
			}
			return;
		}
		hunted = null;
		int mace = Hotbar.find(client, stack -> stack.is(Items.MACE));
		if (client.screen != null || pause > 0 || mace < 0 || player.onGround() || player.isInWater() || player.fallDistance < height.get()
				|| trigger.index() == 1 && !client.options.keyAttack.isDown()) {
			return;
		}
		LivingEntity target = pick(client, range.get() + (steer.on() ? 4 : 0), true);
		if (target == null) {
			return;
		}
		hunted = target;
		if (steer.on()) {
			Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1);
			Vec3 movement = player.getDeltaMovement();
			player.setDeltaMovement(Mth.clamp(way.x * 0.25, -0.35, 0.35), movement.y, Mth.clamp(way.z * 0.25, -0.35, 0.35));
		}
		// As late as possible: the deeper the fall, the harder the slam.
		double above = player.getY() - target.getY();
		if (Targets.reachDistance(player, target) > range.get() || above > 2.4 && above + player.getDeltaMovement().y > 1.2) {
			return;
		}
		Combat.fight(target);
		before = player.getInventory().getSelectedSlot();
		boolean blocking = target instanceof Player enemy && enemy.isBlocking();
		int axe = Hotbar.find(client, stack -> stack.is(ItemTags.AXES));
		if (blocking && axe >= 0) {
			Hotbar.select(client, axe);
			look(player, target);
			Targets.attack(client, target);
			stunned = target;
			wait = gap.asInt() - 1;
			if (gap.asInt() == 0) {
				slam(client, target);
			}
		} else if (!blocking && always.on()) {
			slam(client, target);
		}
	}

	private void look(LocalPlayer player, LivingEntity target) {
		if (silent.on()) {
			float[] rotation = Aim.angles(player.getEyePosition(), target.getBoundingBox().getCenter());
			Rotations.send(player, rotation[0], rotation[1]);
		}
	}

	private void slam(Minecraft client, LivingEntity target) {
		int mace = Hotbar.find(client, stack -> stack.is(Items.MACE));
		if (mace >= 0 && target.isAlive()) {
			Hotbar.select(client, mace);
			look(client.player, target);
			Targets.attack(client, target);
			slams++;
			place = target.position();
			placeAt = AnimationManager.time();
			if (show.on()) {
				Marks.arrival(place, color.argb(), 1.2F);
			}
		}
		if (back.on() && before >= 0) {
			Hotbar.select(client, before);
		}
		stunned = null;
		before = -1;
		pause = 6;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!show.on()) {
			return;
		}
		if (hunted != null && hunted.isAlive()) {
			Vec3 at = hunted.getPosition(partialTick);
			boolean blocks = hunted instanceof Player enemy && enemy.isBlocking();
			int tint = blocks ? ThemeManager.WARNING : color.argb();
			canvas.throughWalls(true);
			float near = (float) Mth.clamp(client.player.getPosition(partialTick).distanceTo(at) / 12, 0, 1);
			canvas.ground(Shape.RING, at.x, at.y + 0.05, at.z, 0.8F + 2.2F * near, 0, tint, 1, 0.88F, 0.04F, 0);
			canvas.label(at.add(0, hunted.getBbHeight() + 0.35, 0), blocks ? "Schild: erst die Axt" : "Streitkolben", String.format(Locale.GERMANY, "%.0f Blöcke Fall", client.player.fallDistance), tint);
			canvas.throughWalls(false);
		}
		float age = (AnimationManager.time() - placeAt) / 1.1F;
		if (place != null && age < 1) {
			float wave = Math.min(1, age * 3);
			canvas.ground(Shape.CRACKS, place.x, place.y + 0.04, place.z, 2.3F, placeAt, Colors.fade(color.argb(), 1 - age), 0.9F, wave, 0, placeAt);
			canvas.ground(Shape.SHOCKWAVE, place.x, place.y + 0.05, place.z, 3.6F, 0, Colors.fade(color.argb(), 1 - wave), 1, 0.1F + 0.85F * wave, 0, 2);
		}
	}
}

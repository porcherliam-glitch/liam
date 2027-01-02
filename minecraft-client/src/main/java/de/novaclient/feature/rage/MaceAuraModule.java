package de.novaclient.feature.rage;

import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import de.novaclient.util.Warp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The server believes you fall from high above, which makes the mace deadly. */
public final class MaceAuraModule extends TargetingModule implements WorldEffect {
	private final ModeSetting when = mode("when", "Wann", "Greift von selbst an", "Nur bei deinen eigenen Treffern");
	private final NumberSetting range = number("range", "Reichweite", 4.5, 2.5, 6, 0.1);
	private final NumberSetting height = number("height", "Fallhöhe", 16, 3, 18, 1);
	private final RangeSetting delay = range("delay", "Pause (Ticks)", 10, 12, 1, 40, 1);
	private final BoolSetting swap = bool("swap", "Streitkolben von selbst nehmen und zurück", true);
	private final NumberSetting least = number("least", "Nur ab freier Höhe", 3, 2, 15, 1);
	private final BoolSetting show = bool("show", "Einschlag zeigen", true);
	private final ThemedColor color = themedColor();
	private Vec3 struck;
	private float struckAt = -100;
	private double struckHeight;
	private int wait;
	private boolean falling;
	private double last;

	public MaceAuraModule() {
		super("mace_exploit", "Mace Aura", Category.RAGE, "Streitkolben trifft vom Boden aus wie nach einem tiefen Fall (MaceExploit).");
	}

	/** Height of the last fall, for the test. */
	public double last() {
		return last;
	}

	/** Only as high as there is room above the head. */
	private double room(Minecraft client) {
		LocalPlayer player = client.player;
		double up = 0;
		while (up < height.get() && client.level.noCollision(player, player.getBoundingBox().expandTowards(0, up + 1, 0))) {
			up++;
		}
		return up;
	}

	/** Called right before an attack is sent. */
	public void beforeAttack(Minecraft client, Entity target) {
		LocalPlayer player = client.player;
		if (!isEnabled() || falling || when.index() == 0 || !(target instanceof LivingEntity) || !player.getMainHandItem().is(Items.MACE) || player.isPassenger()) {
			return;
		}
		double up = room(client);
		if (up >= least.get()) {
			fall(player, up);
			impact(target, up);
		}
	}

	private void impact(Entity target, double up) {
		struck = target.position();
		struckAt = AnimationManager.time();
		struckHeight = up;
		if (show.on()) {
			double floor = Particles.ground(struck.x, struck.y + 0.5, struck.z);
			new Particles.Kind(Model3d.CUBE_SMALL).size(0.07F, 0.5F).life(34).gravity(0.030F).drag(0.95F).spin(0.5F).bounce(floor, 0.35F).color(0xFF6A6676, 0xFF3A3644).fountain(struck.x, struck.y + 0.1, struck.z, 16, 0.34);
		}
	}

	/** A column of light from the height the server believes in, and broken ground. */
	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float age = (AnimationManager.time() - struckAt) / 0.9F;
		if (!show.on() || struck == null || age >= 1) {
			return;
		}
		float fade = 1 - age;
		float wave = Math.min(1, age * 2.5F);
		canvas.beam(struck.x, struck.y, struck.z, 0.45F * fade, (float) struckHeight, Colors.fade(color.argb(), 0.8F * fade), AnimationManager.time() * -3);
		canvas.ground(Shape.SHOCKWAVE, struck.x, struck.y + 0.05, struck.z, 3.2F, 0, Colors.fade(color.argb(), 1 - wave), 1, 0.1F + 0.85F * wave, 0, 1);
		canvas.ground(Shape.CRACKS, struck.x, struck.y + 0.04, struck.z, 2.0F, struckAt, Colors.fade(color.argb(), fade), 0.8F, wave, 0, struckAt);
	}

	private void fall(LocalPlayer player, double up) {
		last = up;
		// A server allows about twenty blocks with the fourth packet of a tick.
		for (int i = 0; i < (up > 9.5 ? 3 : 0); i++) {
			player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(false, player.horizontalCollision));
		}
		Warp.send(player, player.position().add(0, up, 0));
		Warp.send(player, player.position());
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (--wait > 0 || when.index() == 1 || client.screen != null || player.isPassenger() || player.isSpectator()) {
			return;
		}
		LivingEntity target = pick(client, range.get(), true);
		int mace = player.getMainHandItem().is(Items.MACE) ? player.getInventory().getSelectedSlot() : swap.on() ? Hotbar.find(client, stack -> stack.is(Items.MACE)) : -1;
		double up = target == null || mace < 0 ? 0 : room(client);
		if (up < least.get()) {
			return;
		}
		Combat.fight(target);
		int before = player.getInventory().getSelectedSlot();
		Hotbar.select(client, mace);
		float[] rotation = Aim.angles(player.getEyePosition(), target.getBoundingBox().getCenter());
		Rotations.send(player, rotation[0], rotation[1]);
		fall(player, up);
		falling = true;
		impact(target, up);
		Targets.attack(client, target);
		falling = false;
		Warp.landSoftly(player, player.position());
		Hotbar.select(client, before);
		wait = delay.randomInt();
	}
}

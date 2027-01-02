package de.novaclient.feature.rage;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Others see you looking somewhere else, so that they cannot tell where you aim. */
public final class AntiAimModule extends Module implements WorldEffect {
	private final ModeSetting way = mode("way", "Drehung", "Im Kreis", "Zittern", "Rückwärts", "Seitlich", "Zufällig", "Hin und her", "Immer weg vom Gegner", "Kreis mit Pausen");
	private final NumberSetting speed = number("speed", "Grad pro Tick", 35, 5, 120, 5);
	private final ModeSetting pitch = mode("pitch", "Kopf", "Geradeaus", "Nach unten", "Nach oben", "Nicken", "Zufällig");
	private final NumberSetting jitter = number("jitter", "Zusätzliches Zittern (Grad)", 0, 0, 90, 5);
	private final BoolSetting still = bool("still", "Nur im Stehen", false);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting body = bool("body", "An der eigenen Figur zeigen (F5)", true);
	private final BoolSetting arrow = bool("arrow", "Pfeil am Boden zeigt, was andere sehen", true);
	private final ThemedColor color = themedColor();
	private float yaw;
	private float before;
	private boolean active;

	public AntiAimModule() {
		super("spin_bot", "Anti-Aim", Category.RAGE, "Andere sehen dich wild gedreht (Spin Bot, Jitter, Rückwärts). Deine Kamera bleibt normal.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (still.on() && player.input.getMoveVector().lengthSquared() > 0 || fight.on() && Combat.target() == null) {
			active = false;
			return;
		}
		active = true;
		before = yaw;
		ThreadLocalRandom random = ThreadLocalRandom.current();
		boolean even = player.tickCount % 2 == 0;
		yaw = Mth.wrapDegrees(switch (way.index()) {
			case 1 -> player.getYRot() + 180 + (even ? 1 : -1) * speed.asFloat();
			case 2 -> player.getYRot() + 180;
			case 3 -> player.getYRot() + (player.tickCount / 20 % 2 == 0 ? 90 : -90);
			case 4 -> random.nextFloat() * 360;
			case 5 -> player.getYRot() + Mth.sin(player.tickCount * speed.asFloat() / 90) * 120;
			case 6 -> {
				LivingEntity target = Combat.target();
				yield target == null ? player.getYRot() + 180 : Aim.angles(player.getEyePosition(), target.getEyePosition())[0] + 180;
			}
			case 7 -> player.tickCount / 12 % 3 == 0 ? yaw : yaw + speed.asFloat() * 1.4F;
			default -> yaw + speed.asFloat();
		});
		float shown = yaw + (jitter.get() > 0 ? (float) random.nextDouble(-jitter.get(), jitter.get() + 0.01) : 0);
		float head = switch (pitch.index()) {
			case 1 -> 90;
			case 2 -> -90;
			case 3 -> Mth.sin(player.tickCount * 0.8F) * 80;
			case 4 -> random.nextFloat() * 180 - 90;
			default -> 0;
		};
		// Hits, eating and throwing need the real direction.
		if (!Rotations.isActive() && !client.options.keyUse.isDown() && !client.options.keyAttack.isDown()) {
			Rotations.look(shown, head);
		}
		if (body.on()) {
			player.yHeadRot = shown;
			player.yBodyRot = shown;
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!arrow.on() || !active) {
			return;
		}
		Vec3 feet = client.player.getPosition(partialTick);
		double angle = Math.toRadians(Mth.rotLerp(partialTick, before, yaw));
		double x = -Math.sin(angle);
		double z = Math.cos(angle);
		int tint = color.argb();
		canvas.ground(Shape.RING, feet.x, feet.y + 0.03, feet.z, 0.9F, 0, Colors.fade(tint, 0.45F), 1, 0.88F, 0.03F, 0);
		canvas.ground(Shape.ARC, feet.x, feet.y + 0.035, feet.z, 0.9F, (float) Math.atan2(z, x), tint, 1, 0.88F, 0.06F, 0.16F);
		Vec3 tip = feet.add(x * 1.25, 0.04, z * 1.25);
		canvas.ribbon(feet.add(x * 0.35, 0.04, z * 0.35), tip, 0.02F, 0.05F, 0, tint, 1);
		canvas.ground(Shape.GLOW, tip.x, tip.y, tip.z, 0.22F, 0, tint, 1, 0.6F, 0, 0);
	}
}

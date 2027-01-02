package de.novaclient.feature.movement;

import de.novaclient.feature.combat.AimPoint;
import de.novaclient.feature.combat.TargetingModule;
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
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Targets;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Circles around an opponent and keeps the wanted distance. */
public final class TargetStrafeModule extends TargetingModule implements WorldEffect {
	private final ModeSetting when = mode("when", "Wann", "Sobald ein Gegner nah ist", "Solange du W hältst", "Solange du springst", "Erst nach dem ersten Treffer");
	private final NumberSetting range = number("range", "Ab Entfernung zum Gegner", 6, 3, 16, 0.5);
	private final NumberSetting distance = number("distance", "Abstand halten", 2.6, 1, 6, 0.1);
	private final NumberSetting charging = number("charging", "Beim Nachladen weiter weg (Blöcke)", 1, 0, 3, 0.1);
	private final ModeSetting speed = mode("speed", "Tempo", "Sprint", "Gehen", "Eigenes Tempo");
	private final NumberSetting own = number("own", "Eigenes Tempo", 0.32, 0.1, 0.9, 0.01);
	private final ModeSetting side = mode("side", "Richtung", "Wechselt an Hindernissen", "Zufällig", "Immer links", "Immer rechts", "Mit A und D");
	private final NumberSetting predict = number("predict", "Bewegung des Gegners mitrechnen (Ticks)", 2, 0, 8, 1);
	private final BoolSetting careful = bool("careful", "Bei wenig Leben mehr Abstand", true);
	private final BoolSetting jump = bool("jump", "Dabei springen", false);
	private final BoolSetting edges = bool("edges", "Nicht über Kanten laufen", true);
	private final BoolSetting look = bool("look", "Gegner ansehen", true);
	private final NumberSetting lookSpeed = number("look_speed", "Kamera-Tempo", 45, 5, 100, 5);
	private final BoolSetting ring = bool("ring", "Kreis am Boden zeigen", true);
	private final ThemedColor color = themedColor();
	private LivingEntity target;
	private int direction = 1;
	private int changed;

	public TargetStrafeModule() {
		super("target_strafe", "Target Strafe", Category.MOVEMENT, "Läuft im Kreis um deinen Gegner und hält den Abstand. S oder Schleichen hält an.");
		own.showIf(() -> speed.index() == 2);
		lookSpeed.showIf(look::on);
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		target = null;
	}

	/** True while circling, for the bots and the test. */
	public boolean isCircling() {
		return target != null;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		changed++;
		boolean wanted = client.screen == null && !player.isFallFlying() && !player.isPassenger() && !player.getAbilities().flying && switch (when.index()) {
			case 1 -> client.options.keyUp.isDown();
			case 2 -> client.options.keyJump.isDown();
			default -> true;
		};
		target = wanted ? pick(client, range.get(), false) : null;
		if (when.index() == 3 && target != Combat.target()) {
			target = null;
		}
		// Sneaking and walking backwards mean: leave me alone.
		if (target == null || client.options.keyShift.isDown() || client.options.keyDown.isDown()) {
			target = null;
			return;
		}
		if (look.on()) {
			Aim.at(Aim.WORK, AimPoint.of(target, 0, 0), lookSpeed.asFloat());
		}
		switch (side.index()) {
			case 1 -> {
				if (changed > 15 && player.getRandom().nextInt(30) == 0) {
					turn();
				}
			}
			case 2 -> direction = -1;
			case 3 -> direction = 1;
			case 4 -> direction = client.options.keyLeft.isDown() ? -1 : client.options.keyRight.isDown() ? 1 : direction;
			default -> {
			}
		}
		if (player.horizontalCollision && changed > 6 && side.index() < 2) {
			turn();
		}
		// While the weapon charges there is nothing to win close to the opponent.
		boolean empty = player.getAttackStrengthScale(0) < 0.7F && player.getMainHandItem().has(DataComponents.WEAPON);
		double radius = distance.get() + (empty ? charging.get() : 0);
		if (careful.on() && player.getHealth() < 8) {
			radius += (8 - player.getHealth()) * 0.2;
		}
		Vec3 middle = target.position().add(Targets.movement(target).multiply(predict.get(), 0, predict.get()));
		Vec3 way = Circling.way(player.position(), middle, radius, direction);
		if (edges.on() && player.onGround() && !Circling.isSafe(client.level, player.position(), way)) {
			if (changed > 6) {
				turn();
			}
			way = Circling.way(player.position(), middle, radius, direction);
			if (!Circling.isSafe(client.level, player.position(), way)) {
				return;
			}
		}
		boolean hop = player.onGround() && (jump.on() || when.index() == 2 || player.horizontalCollision) || player.isInWater();
		Walker.move(speed.index() == 2 ? way.scale(0.01) : way, hop, false, speed.index() == 0);
		if (speed.index() == 2) {
			player.setDeltaMovement(way.x * own.get(), player.getDeltaMovement().y, way.z * own.get());
		}
	}

	private void turn() {
		direction = -direction;
		changed = 0;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (ring.on() && target != null) {
			Vec3 at = target.getPosition(partialTick);
			float size = (float) ((distance.get() + target.getBbWidth() / 2) / 0.9);
			canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, size, 0, Colors.fade(color.argb(), 0.35F), 1, 0.9F, 0.010F, 0);
			float time = AnimationManager.time() * direction;
			for (int i = 0; i < 2; i++) {
				canvas.ground(Shape.ARC, at.x, at.y + 0.045, at.z, size, time * 1.8F + i * Mth.PI, color.argb(), 1, 0.9F, 0.024F, 0.20F);
			}
		}
	}
}

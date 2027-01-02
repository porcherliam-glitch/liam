package de.novaclient.feature.movement;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;

public final class SpeedBoostModule extends Module {
	/** Blocks per tick while sprinting without any boost. */
	private static final double SPRINT_SPEED = 0.2806;

	private final ModeSetting type = mode("type", "Art", "Am Boden", "Mit Sprüngen", "Boden und Luft", "Kleine schnelle Hüpfer");
	private final NumberSetting factor = number("factor", "Faktor", 1.3, 1.05, 3, 0.05);
	private final NumberSetting hop = number("hop", "Höhe der Sprünge", 0.42, 0.1, 0.6, 0.01);
	private final BoolSetting turn = bool("turn", "In der Luft sofort lenken", true);
	private final BoolSetting water = bool("water", "Auch im Wasser", false);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting dust = bool("dust", "Lichtstreifen hinter dir", true);
	private final BoolSetting hurt = bool("hurt", "Aus, wenn du getroffen wirst", false);

	public SpeedBoostModule() {
		super("speed", "Speed", Category.MOVEMENT, "Lässt dich schneller laufen, auf Wunsch mit Sprüngen.");
		hop.showIf(() -> type.index() == 1);
		turn.showIf(() -> type.index() == 1);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		Vec2 input = player.input.getMoveVector();
		if (player.isShiftKeyDown() || player.isInWater() && !water.on() || input.lengthSquared() == 0 || player.isFallFlying() || player.getAbilities().flying
				|| player.onClimbable() || fight.on() && Combat.target() == null || hurt.on() && player.hurtTime > 0) {
			return;
		}
		double yaw = Math.toRadians(player.getYRot()) - Math.atan2(input.x, input.y);
		double speed = SPRINT_SPEED * factor.get();
		double up = player.getDeltaMovement().y;
		if (!player.onGround()) {
			if (type.index() == 0 || type.index() == 1 && !turn.on()) {
				return;
			}
		} else if (type.index() == 1 && !client.options.keyJump.isDown()) {
			up = hop.get();
		}
		if (type.index() == 3) {
			// Up a little and down again at once
			up = player.onGround() ? 0.40 : player.fallDistance > 0 || up > 0.3 ? -0.45 : up;
		}
		if (dust.on()) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			int tint = ThemeManager.accentWave(AnimationManager.time() * 2);
			new Particles.Kind(Shape.SPARK).size(0.07F, 0.5F).life(12).drag(0.85F).tail(4).color(Colors.mix(tint, 0xFFFFFFFF, 0.5F), tint)
					.add(player.getX() + random.nextGaussian() * 0.2, player.getY() + 0.1 + random.nextDouble() * 0.5, player.getZ() + random.nextGaussian() * 0.2, Math.sin(yaw) * 0.12, 0.01, -Math.cos(yaw) * 0.12);
		}
		player.setDeltaMovement(-Math.sin(yaw) * speed, up, Math.cos(yaw) * speed);
	}
}

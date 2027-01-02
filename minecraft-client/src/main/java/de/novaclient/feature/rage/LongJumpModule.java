package de.novaclient.feature.rage;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** One huge jump. */
public final class LongJumpModule extends Module implements WorldEffect {
	private final ModeSetting mode = mode("mode", "Sprung", "Weit", "Hoch", "Zum Gegner", "Wohin du läufst");
	private final NumberSetting speed = number("speed", "Weite (Blöcke pro Tick)", 1.0, 0.4, 3, 0.1);
	private final NumberSetting height = number("height", "Höhe", 0.5, 0.2, 2, 0.05);
	private final BoolSetting hold = bool("hold", "Schwung bis zur Landung halten", true);
	private final BoolSetting soft = bool("soft", "Ohne Fallschaden landen", true);
	private final BoolSetting show = bool("show", "Landeplatz und Wellen zeigen", true);
	private final ThemedColor color = themedColor();
	private Vec3 goal;
	private boolean flying;
	private Vec3 way = Vec3.ZERO;

	public LongJumpModule() {
		super("long_jump", "Long Jump", Category.RAGE, "Eigene Taste: springt extrem weit, hoch oder direkt zum Gegner.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		flying = false;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!flying) {
			if (!player.onGround()) {
				return;
			}
			double yaw = Math.toRadians(player.getYRot());
			way = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			Vec2 keys = player.input.getMoveVector();
			if (mode.index() == 3 && keys.lengthSquared() > 0) {
				way = new Vec3(keys.x * Math.cos(yaw) - keys.y * Math.sin(yaw), 0, keys.y * Math.cos(yaw) + keys.x * Math.sin(yaw)).normalize();
			}
			double tempo = speed.get();
			if (mode.index() == 2) {
				LivingEntity target = Targets.nearest(client, 40, true, entity -> Targets.matches(entity, true, true, false));
				if (target != null) {
					Vec3 to = target.position().subtract(player.position()).multiply(1, 0, 1);
					way = to.length() < 0.1 ? Vec3.ZERO : to.normalize();
					// As long in the air as the height allows: land next to the opponent
					tempo = Math.min(speed.get(), Math.max(0, to.length() - 1.5) / (height.get() / 0.08 * 2 + 1));
				}
			}
			player.setDeltaMovement(mode.index() == 1 ? player.getDeltaMovement().x : way.x * tempo, mode.index() == 1 ? height.get() * 2 : height.get(),
					mode.index() == 1 ? player.getDeltaMovement().z : way.z * tempo);
			way = way.scale(tempo);
			flying = true;
			if (show.on()) {
				Marks.arrival(player.position(), color.argb(), 1);
				double ticks = player.getDeltaMovement().y / 0.08 * 2;
				Vec3 end = player.position().add(way.scale(ticks));
				goal = new Vec3(end.x, Particles.ground(end.x, player.getY() + 1, end.z), end.z);
			}
			return;
		}
		if (soft.on() && player.getDeltaMovement().y < -0.5) {
			player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision));
		}
		if (player.onGround() || player.isInWater() || player.horizontalCollision) {
			if (show.on()) {
				Marks.arrival(player.position(), color.argb(), 1.2F);
			}
			setEnabled(false);
			return;
		}
		if (hold.on() && mode.index() != 1) {
			player.setDeltaMovement(way.x, player.getDeltaMovement().y, way.z);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		goal = null;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on() && flying && goal != null && mode.index() != 1) {
			float time = AnimationManager.time();
			canvas.ground(Shape.RING, goal.x, goal.y + 0.05, goal.z, 1.1F, 0, color.argb(), 1, 0.7F + 0.15F * Mth.sin(time * 9), 0.05F, 0);
			canvas.beam(goal.x, goal.y, goal.z, 0.25F, 3, Colors.fade(color.argb(), 0.6F), time);
		}
	}
}

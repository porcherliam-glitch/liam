package de.novaclient.feature.movement;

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
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AirStuckModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Art", "Ganz stehen bleiben", "Nur nicht fallen", "Langsam sinken");
	private final NumberSetting fall = number("fall", "Sinken (Blöcke/s)", 1, 0.2, 5, 0.2);
	private final NumberSetting seconds = number("seconds", "Von selbst aus nach (Sek., 0 = nie)", 0, 0, 30, 0.5);
	private final BoolSetting hurt = bool("hurt", "Aus, wenn du getroffen wirst", false);
	private final BoolSetting show = bool("show", "Plattform aus Licht unter dir", true);
	private final ThemedColor color = themedColor();
	private Vec3 place;
	private int ticks;

	public AirStuckModule() {
		super("air_stuck", "AirStuck", Category.MOVEMENT, "Bleibt genau dort in der Luft stehen, wo du bist.");
		fall.showIf(() -> type.index() == 2);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		place = client.player == null ? null : client.player.position();
		ticks = 0;
	}

	@Override
	public void onTick(Minecraft client) {
		if (seconds.get() > 0 && ++ticks > seconds.get() * 20 || hurt.on() && client.player.hurtTime > 0) {
			setEnabled(false);
			return;
		}
		if (type.index() > 0) {
			Vec3 movement = client.player.getDeltaMovement();
			client.player.setDeltaMovement(movement.x, type.index() == 1 ? Math.max(0, movement.y) : Math.max(movement.y, -fall.get() / 20), movement.z);
			return;
		}
		if (place == null || place.distanceToSqr(client.player.position()) > 25) {
			place = client.player.position();
		}
		client.player.setDeltaMovement(Vec3.ZERO);
		client.player.setPos(place);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on() && !client.player.onGround()) {
			Vec3 at = client.player.getPosition(partialTick);
			float time = AnimationManager.time();
			canvas.ground(Shape.HEX, at.x, at.y - 0.03, at.z, 0.85F, time * 0.5F, color.argb(), 1, 0.86F, 0.05F, 0);
			canvas.ground(Shape.DISC, at.x, at.y - 0.04, at.z, 0.75F, 0, Colors.fade(color.argb(), 0.22F + 0.08F * Mth.sin(time * 4)), 1, 0.3F, 0, 0);
		}
	}
}

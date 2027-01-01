package de.novaclient.feature.hud;

import de.novaclient.module.HudModule;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Arrows around the crosshair that point to other players. */
public final class ArrowsModule extends HudModule {
	private static final float SIZE = 190;

	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 64, 16, 128, 8);

	public ArrowsModule() {
		super("arrows", "Pfeile zu Spielern", "Pfeile um das Fadenkreuz zeigen zu Spielern in der Nähe.", 0.5, 0.5, false);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return SIZE;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return SIZE;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		if (client.player == null) {
			return;
		}
		if (preview) {
			arrow(canvas, 0.6F, ThemeManager.accent(0), 1);
			arrow(canvas, 2.4F, ThemeManager.accent(1), 1);
			return;
		}
		float yaw = client.gameRenderer.getMainCamera().yRot();
		for (Player player : client.level.players()) {
			double away = player.distanceTo(client.player);
			if (player == client.player || away > range.get()) {
				continue;
			}
			double dx = player.getX() - client.player.getX();
			double dz = player.getZ() - client.player.getZ();
			float angle = (float) (Math.atan2(dz, dx) - Math.toRadians(yaw) - Math.PI / 2);
			arrow(canvas, angle, Targets.isFriend(player) ? ThemeManager.SUCCESS : ThemeManager.accent(0), (float) Mth.clamp(1.3 - away / range.get(), 0.25, 1));
		}
	}

	/** @param angle 0 points up, clockwise */
	private static void arrow(Canvas canvas, float angle, int color, float strength) {
		float radius = SIZE / 2 - 16;
		float x = SIZE / 2 + Mth.sin(angle) * radius;
		float y = SIZE / 2 - Mth.cos(angle) * radius;
		canvas.arrow(x, y, 9, angle, Colors.fade(color, strength));
	}
}

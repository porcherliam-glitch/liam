package de.novaclient.feature.hud;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Arrows around the crosshair that point to other players. */
public final class ArrowsModule extends HudModule {
	private static final float SIZE = 190;

	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 64, 16, 128, 8);

	private final NumberSetting radius = number("radius", "Abstand vom Fadenkreuz", 79, 25, 85, 1);
	private final NumberSetting size = number("size", "Größe der Pfeile", 9, 4, 20, 1);
	private final BoolSetting monsters = bool("monsters", "Auch Monster", false);
	private final BoolSetting hide = bool("hide", "Ausblenden, wenn du ihn siehst", false);
	private final BoolSetting meters = bool("meters", "Entfernung zeigen", false);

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
		for (Entity player : client.level.entitiesForRendering()) {
			if (!Targets.matches(player, true, monsters.on(), false) && !(player instanceof Player friend && Targets.isFriend(friend))) {
				continue;
			}
			double away = player.distanceTo(client.player);
			if (player == client.player || away > range.get()) {
				continue;
			}
			double dx = player.getX() - client.player.getX();
			double dz = player.getZ() - client.player.getZ();
			float angle = (float) (Math.atan2(dz, dx) - Math.toRadians(yaw) - Math.PI / 2);
			if (hide.on() && Math.abs(Mth.wrapDegrees(Math.toDegrees(angle))) < 35) {
				continue;
			}
			int color = player instanceof Player friend ? Targets.isFriend(friend) ? ThemeManager.SUCCESS : ThemeManager.accent(0) : ThemeManager.WARNING;
			float strength = (float) Mth.clamp(1.3 - away / range.get(), 0.25, 1);
			arrow(canvas, angle, color, strength);
			if (meters.on()) {
				float inner = radius.asFloat() - 15;
				canvas.textMiddle(UiFont.SEMIBOLD, 9, String.valueOf(Math.round(away)), SIZE / 2 + Mth.sin(angle) * inner, SIZE / 2 - Mth.cos(angle) * inner, Colors.fade(ThemeManager.TEXT, strength));
			}
		}
	}

	/** @param angle 0 points up, clockwise */
	private void arrow(Canvas canvas, float angle, int color, float strength) {
		float x = SIZE / 2 + Mth.sin(angle) * radius.asFloat();
		float y = SIZE / 2 - Mth.cos(angle) * radius.asFloat();
		canvas.arrow(x, y, size.asFloat(), angle, Colors.fade(color, strength));
	}
}

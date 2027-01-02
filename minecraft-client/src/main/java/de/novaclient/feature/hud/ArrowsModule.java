package de.novaclient.feature.hud;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Arrows or arcs around the crosshair that point to other players. */
public final class ArrowsModule extends HudModule {
	private static final float SIZE = 210;
	private final ModeSetting form = mode("form", "Form", "Pfeil", "Bogen", "Kopf des Spielers", "Radar");
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 64, 16, 128, 8);
	private final NumberSetting radius = number("radius", "Abstand vom Fadenkreuz", 79, 25, 92, 1);
	private final NumberSetting size = number("size", "Größe der Pfeile", 9, 4, 20, 1);
	private final BoolSetting monsters = bool("monsters", "Auch Monster", false);
	private final BoolSetting hide = bool("hide", "Ausblenden, wenn du ihn siehst", false);
	private final BoolSetting meters = bool("meters", "Entfernung zeigen", false);
	private final BoolSetting behind = bool("behind", "Rot, wenn jemand hinter dir ist", true);

	public ArrowsModule() {
		super("arrows", "Pfeile zu Spielern", "Pfeile, Bögen, Köpfe oder ein Radar um das Fadenkreuz zeigen zu Spielern in der Nähe.", 0.5, 0.5, false);
		radius.showIf(() -> form.index() != 3);
		size.showIf(() -> form.index() != 3);
		hide.showIf(() -> form.index() != 3);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return form.index() == 3 ? 120 : SIZE;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return form.index() == 3 ? 120 : SIZE;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		if (client.player == null) {
			return;
		}
		boolean radar = form.index() == 3;
		if (radar) {
			plate(canvas, 0, 0, width, height, 60);
			for (int i = 1; i <= 3; i++) {
				canvas.arc(60, 60, 18 * i + 2, 0.8F, 0, 1, 0x20FFFFFF, 0x20FFFFFF);
			}
			canvas.rect(59.6F, 6, 0.8F, 108, 0, 0x16FFFFFF);
			canvas.rect(6, 59.6F, 108, 0.8F, 0, 0x16FFFFFF);
			float turn = AnimationManager.time() * 0.35F;
			for (int i = 0; i < 12; i++) {
				canvas.arc(60, 60, 55, 53, turn - i * 0.012F, 0.012F, Colors.fade(ThemeManager.accent(0), 0.20F * (1 - i / 12F)), Colors.fade(ThemeManager.accent(0), 0.20F * (1 - i / 12F)));
			}
			canvas.arrow(60, 60, 7, 0, 0xFFFFFFFF);
		}
		if (preview) {
			mark(canvas, null, 0.6F, 14, ThemeManager.accent(0), 1, radar);
			mark(canvas, null, 2.4F, 40, ThemeManager.accent(1), 0.8F, radar);
			return;
		}
		float yaw = client.gameRenderer.getMainCamera().yRot();
		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Entity other : client.level.entitiesForRendering()) {
			if (!Targets.matches(other, true, monsters.on(), false) && !(other instanceof Player friend && Targets.isFriend(friend))) {
				continue;
			}
			double away = other.distanceTo(client.player);
			if (other == client.player || away > range.get()) {
				continue;
			}
			Vec3 way = other.getPosition(partialTick).subtract(client.player.getPosition(partialTick));
			float angle = (float) (Math.atan2(way.z, way.x) - Math.toRadians(yaw) - Math.PI / 2);
			float turned = (float) Math.abs(Mth.wrapDegrees(Math.toDegrees(angle)));
			if (hide.on() && !radar && turned < 35) {
				continue;
			}
			boolean friend = other instanceof Player player && Targets.isFriend(player);
			int color = friend ? ThemeManager.SUCCESS : !(other instanceof Player) ? ThemeManager.WARNING : behind.on() && turned > 110 && away < 16 ? ThemeManager.ERROR : ThemeManager.accent(0);
			mark(canvas, other, angle, away, color, (float) Mth.clamp(1.3 - away / range.get(), 0.3, 1), radar);
		}
	}

	/** @param angle 0 points up, clockwise */
	private void mark(Canvas canvas, Entity other, float angle, double away, int color, float strength, boolean radar) {
		if (radar) {
			float far = (float) Math.min(1, away / range.get()) * 54;
			float x = 60 + Mth.sin(angle) * far;
			float y = 60 - Mth.cos(angle) * far;
			canvas.shadow(x - 3, y - 3, 6, 6, 3, 6, Colors.fade(color, 0.8F));
			canvas.circle(x, y, 2.8F, color);
			return;
		}
		float middle = SIZE / 2;
		float x = middle + Mth.sin(angle) * radius.asFloat();
		float y = middle - Mth.cos(angle) * radius.asFloat();
		switch (form.index()) {
			case 1 -> {
				// The closer, the longer
				float length = (float) Mth.clamp(0.16 - away / range.get() * 0.12, 0.03, 0.16);
				float from = angle / Mth.TWO_PI - length / 2;
				canvas.arc(middle, middle, radius.asFloat() + size.asFloat() * 0.55F, size.asFloat() * 0.55F, from, length, Colors.fade(color, strength), Colors.fade(color, strength));
				canvas.shadow(x - 5, y - 5, 10, 10, 5, 10, Colors.fade(color, 0.35F * strength));
			}
			case 2 -> {
				float big = size.asFloat() * 1.7F;
				canvas.shadow(x - big / 2, y - big / 2, big, big, 4, 7, Colors.fade(color, 0.7F * strength));
				canvas.rect(x - big / 2 - 1.4F, y - big / 2 - 1.4F, big + 2.8F, big + 2.8F, 4, Colors.fade(color, strength));
				canvas.save();
				canvas.opacity(strength);
				if (other instanceof AbstractClientPlayer player) {
					canvas.face(player.getSkin(), x - big / 2, y - big / 2, big);
				} else {
					canvas.rect(x - big / 2, y - big / 2, big, big, 3, ThemeManager.panel());
					canvas.icon(other == null ? "user-round" : "skull", x, y, big * 0.7F, 0xFFFFFFFF);
				}
				canvas.restore();
				float outer = radius.asFloat() + big * 0.5F + 6;
				canvas.arrow(middle + Mth.sin(angle) * outer, middle - Mth.cos(angle) * outer, 4, angle, Colors.fade(color, strength));
			}
			default -> canvas.arrow(x, y, size.asFloat(), angle, Colors.fade(color, strength));
		}
		if (meters.on()) {
			float inner = radius.asFloat() - 16;
			canvas.textMiddle(UiFont.SEMIBOLD, 9, String.valueOf(Math.round(away)), middle + Mth.sin(angle) * inner, middle - Mth.cos(angle) * inner, Colors.fade(ThemeManager.TEXT, strength));
		}
	}

	@Override
	public boolean takesRoom() {
		return false;
	}
}

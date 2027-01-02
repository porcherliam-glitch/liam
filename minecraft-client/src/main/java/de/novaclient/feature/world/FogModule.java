package de.novaclient.feature.world;

import java.util.List;

import de.novaclient.fx.Body;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Colored fog, mist above the ground, or none at all. The fog mixin asks this module. */
public final class FogModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Art", "Farbiger Nebel", "Kein Nebel", "Nur Bodennebel");
	private final NumberSetting distance = number("distance", "Sichtweite im Nebel (Blöcke)", 70, 10, 250, 5);
	private final NumberSetting softness = number("softness", "Weicher Übergang (%)", 80, 10, 100, 5);
	private final ModeSetting paint = mode("paint", "Farbe wechselt", "Nie", "Mit der Tageszeit", "Langsam durch alle Farben");
	private final BoolSetting breathe = bool("breathe", "Atmet langsam", false);
	private final NumberSetting mist = number("mist", "Bodennebel (%)", 0, 0, 100, 5);
	private final ThemedColor color = themedColor();

	public FogModule() {
		super("fog", "Fog", Category.WORLD, "Farbiger Nebel in der Ferne, Nebelschwaden über dem Boden oder gar kein Nebel.");
		for (Setting<?> setting : List.of(distance, softness, breathe)) {
			setting.showIf(() -> type.index() == 0);
		}
	}

	public boolean changesColor() {
		return isEnabled() && type.index() == 0;
	}

	public int color() {
		float time = AnimationManager.time();
		if (paint.index() == 2) {
			return Colors.fromHsv(time * 0.012F % 1, 0.45F, 0.85F, 1);
		}
		ClientLevel level = Minecraft.getInstance().level;
		if (paint.index() == 1 && level != null) {
			long day = level.getDayTime() % 24000;
			int noon = 0xFFBFD6F2;
			int evening = 0xFFF0946A;
			int night = 0xFF1A1C38;
			return day < 10500 ? noon : day < 12800 ? Colors.mix(noon, evening, (day - 10500) / 2300F) : day < 14300 ? Colors.mix(evening, night, (day - 12800) / 1500F)
					: day < 22000 ? night : day < 23200 ? Colors.mix(night, evening, (day - 22000) / 1200F) : Colors.mix(evening, noon, (day - 23200) / 800F);
		}
		// The pure accent color would be too loud for half of the picture.
		return color.followsTheme().on() ? Colors.mix(color.argb(), 0xFFAEB8D8, 0.45F) : color.own().argb();
	}

	public void change(FogData fog) {
		if (type.index() == 2) {
			return;
		}
		if (type.index() == 0) {
			float end = distance.asFloat() * (breathe.on() ? 1 + 0.22F * Mth.sin(AnimationManager.time() * 0.35F) : 1);
			fog.environmentalEnd = end;
			fog.environmentalStart = end * (1 - softness.asFloat() / 100);
			// The sky disappears in the fog too.
			fog.skyEnd = end;
			fog.cloudEnd = end;
		} else {
			fog.environmentalStart = fog.renderDistanceStart = 1_000_000;
			fog.environmentalEnd = fog.renderDistanceEnd = 1_000_100;
		}
	}

	/** Large soft clouds that crawl over the ground around you. */
	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float strength = (type.index() == 2 ? Math.max(40, mist.asFloat()) : mist.asFloat()) / 100;
		if (strength <= 0) {
			return;
		}
		float time = AnimationManager.time();
		Vec3 camera = canvas.camera();
		int tint = Colors.mix(color(), 0xFFE8ECFA, 0.35F);
		float light = Math.max(0.35F, Body.light(client, camera));
		tint = Colors.mix(0xFF000000, tint, light);
		double cell = 5.5;
		int around = 5;
		long baseX = Mth.lfloor((camera.x + time * 0.35) / cell);
		long baseZ = Mth.lfloor(camera.z / cell);
		for (int i = -around; i <= around; i++) {
			for (int j = -around; j <= around; j++) {
				long cx = baseX + i;
				long cz = baseZ + j;
				int seed = (int) (cx * 73856093L ^ cz * 19349663L);
				float one = (seed & 1023) / 1023F;
				float two = (seed >>> 10 & 1023) / 1023F;
				double x = (cx + one) * cell - time * 0.35;
				double z = (cz + two) * cell;
				double ground = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
				double away = Math.hypot(x - camera.x, z - camera.z);
				float fade = Mth.clamp((float) (1 - away / (cell * around)) * 2, 0, 1) * Mth.clamp((float) away / 4 - 0.3F, 0, 1);
				if (fade <= 0 || Math.abs(ground - camera.y) > 14) {
					continue;
				}
				float size = 3.8F + 2.0F * two;
				// Drawn nearer to the camera, otherwise the ground would cut the clouds off in a hard line
				canvas.front(Shape.SMOKE, x, ground + 0.5 + 0.4 * one, z, size, one * 6 + time * 0.04F * (two - 0.5F), Colors.fade(tint, 0.42F * strength * fade), 0, 0, 0, seed & 63, 0.38F);
				canvas.ground(Shape.SMOKE, x, ground + 0.12 + 0.25 * two, z, size * 1.3F, two * 6 - time * 0.03F, Colors.fade(tint, 0.30F * strength * fade), 0, 0, 0, seed >>> 6 & 63);
			}
		}
	}
}

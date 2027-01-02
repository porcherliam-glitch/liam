package de.novaclient.feature.world;

import java.util.Arrays;
import java.util.Random;

import de.novaclient.fx.Shape;
import de.novaclient.fx.SkyPainter;
import de.novaclient.fx.SkyPictures;
import de.novaclient.fx.SkyStyle;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Replaces the sky of the game. */
public final class SkyModule extends Module implements WorldEffect {
	private final ModeSetting style = mode("style", "Himmel", SkyStyle.titles());
	private final ModeSetting change = mode("change", "Wechsel", "Immer derselbe", "Jede Minute ein anderer", "Nach der Tageszeit");
	private final NumberSetting turn = number("turn", "Drehen (Grad)", 0, 0, 355, 5);
	private final BoolSetting shooting = bool("shooting", "Sternschnuppen am Himmel", true);
	private final ModeSetting colors = mode("colors", "Farben", "Passend", "Vom Theme", "Eigene");
	private final ColorSetting ownTop = color("top", "Eigene Farbe oben", 0xFF1B1E5A, false);
	private final ColorSetting ownHorizon = color("horizon", "Eigene Farbe am Horizont", 0xFFFF9E7A, false);
	private final ColorSetting ownAccent = color("accent", "Eigene Leuchtfarbe", 0xFFFFE3B0, false);
	private final NumberSetting tint = number("tint", "HD-Bilder einfärben (%)", 40, 0, 100, 5);
	private final NumberSetting stars = number("stars", "Sterne (%)", 100, 0, 200, 10);
	private final NumberSetting brightness = number("brightness", "Helligkeit (%)", 100, 30, 160, 5);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 0, 400, 10);
	private final ModeSetting quality = mode("quality", "Qualität", "Hoch", "Mittel", "Niedrig");
	private final BoolSetting fog = bool("fog", "Nebel an den Himmel anpassen", true);
	private final BoolSetting noClouds = bool("no_clouds", "Wolken ausblenden", true);

	private SkyStyle shown;

	public SkyModule() {
		super("sky", "CustomSky", Category.WORLD, "Eigener Himmel: neun große HD-Bilder (Erdaufgang, Blutmond, Ringplanet …) und acht bewegte Himmel, drehbar, mit Sternschnuppen.");
		tint.showIf(() -> style().picture() != null && colors.index() > 0);
		quality.showIf(() -> style().picture() == null);
		ownTop.showIf(() -> colors.index() == 2);
		ownHorizon.showIf(() -> colors.index() == 2);
		ownAccent.showIf(() -> colors.index() == 2);
	}

	private SkyStyle style() {
		SkyStyle wanted = wanted();
		if (wanted == shown || shown == null) {
			return shown = wanted;
		}
		// The old sky stays until the picture of the new one has been loaded.
		if (wanted.picture() == null || SkyPictures.isReady(wanted)) {
			shown = wanted;
		} else if (change.index() > 0) {
			SkyPictures.prepare(wanted);
		} else {
			shown = wanted;
		}
		return shown;
	}

	private SkyStyle wanted() {
		Minecraft client = Minecraft.getInstance();
		if (change.index() == 1) {
			SkyStyle[] pictures = Arrays.stream(SkyStyle.values()).filter(one -> one.picture() != null).toArray(SkyStyle[]::new);
			return pictures[(int) (System.currentTimeMillis() / 60_000 % pictures.length)];
		}
		if (change.index() == 2 && client.level != null) {
			long time = client.level.getDayTime() % 24000;
			return time < 11500 ? SkyStyle.HD_SUMMER : time < 13600 ? SkyStyle.HD_SUNSET : time < 18000 ? SkyStyle.HD_NEBULA : time < 22300 ? SkyStyle.HD_MILKY_WAY : SkyStyle.HD_ROSE;
		}
		return SkyStyle.of(style.get());
	}

	/** Color right above you. */
	public int top() {
		return switch (colors.index()) {
			case 1 -> Colors.mix(0xFF04040A, ThemeManager.primary(), style().isBright() ? 0.55F : 0.10F);
			case 2 -> ownTop.argb();
			default -> style().top();
		};
	}

	private int horizon() {
		return switch (colors.index()) {
			case 1 -> Colors.mix(0xFF06060E, ThemeManager.secondary(), style().isBright() ? 0.75F : 0.28F);
			case 2 -> ownHorizon.argb();
			default -> style().horizon();
		};
	}

	private int accent() {
		return switch (colors.index()) {
			case 1 -> Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, style() == SkyStyle.DREAM ? 0.6F : 0);
			case 2 -> ownAccent.argb();
			default -> style().accent();
		};
	}

	public void draw() {
		int detail = quality.is("Hoch") ? 5 : quality.is("Mittel") ? 4 : 3;
		SkyPainter.draw(style(), top(), horizon(), accent(), speed.asFloat() / 100, brightness.asFloat() / 100, detail, stars.asFloat() / 100, quality.is("Niedrig"), colors.index() == 0 ? 0 : tint.asFloat() / 100, (float) Math.toRadians(turn.get()));
	}

	/** Direction of the brightest place in the sky, or null if there is none. */
	public Vector3f sun() {
		Vector3f place = switch (style()) {
			case RETRO_SUN -> new Vector3f(0, 0.17F, -1).normalize();
			case GRADIENT -> new Vector3f(0, 0.10F, -1).normalize();
			case BLACK_HOLE -> new Vector3f(0.25F, 0.48F, -1).normalize();
			case DREAM -> new Vector3f(0.6F, 0.35F, -0.7F).normalize();
			case HD_SUNSET -> new Vector3f(0, 0.055F, -1).normalize();
			case HD_SUMMER -> new Vector3f(0.55F, 0.62F, -0.6F).normalize();
			case HD_EARTH -> new Vector3f(0.85F, 0.42F, 0.18F).normalize();
			case HD_ROSE -> new Vector3f(0.55F, 0.06F, -0.8F).normalize();
			case HD_BLOOD -> new Vector3f(0.06F, 0.40F, -1).normalize();
			default -> null;
		};
		return place == null ? null : place.rotateY((float) -Math.toRadians(turn.get()));
	}

	public int sunColor() {
		return accent();
	}

	public boolean changesFog() {
		return isEnabled() && fog.on();
	}

	/** Exactly the color of the sky at the horizon, so that distant blocks melt into it. */
	public int fogColor() {
		return SkyPainter.atHorizon(style(), horizon(), brightness.asFloat() / 100);
	}

	public boolean hidesClouds() {
		return isEnabled() && noClouds.on();
	}

	/** Every few seconds a short line of light far away. Time decides everything, so nothing has to be stored. */
	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!shooting.on() || style().isBright()) {
			return;
		}
		float time = AnimationManager.time();
		for (int lane = 0; lane < 2; lane++) {
			float length = 5.5F + lane * 3.1F;
			int number = (int) (time / length);
			float age = time % length;
			if (age > 1.1F) {
				continue;
			}
			Random random = new Random(number * 7919L + lane * 31L);
			double yaw = random.nextDouble() * Math.PI * 2;
			double up = 0.45 + random.nextDouble() * 0.6;
			Vec3 start = new Vec3(Math.cos(yaw) * Math.cos(up), Math.sin(up), Math.sin(yaw) * Math.cos(up)).scale(150);
			Vec3 way = new Vec3(random.nextGaussian(), -0.35 - random.nextDouble() * 0.4, random.nextGaussian()).normalize();
			float share = age / 1.1F;
			Vec3 head = canvas.camera().add(start).add(way.scale(95 * share));
			float fade = Mth.sin(share * Mth.PI);
			canvas.ribbon(head.subtract(way.scale(26 * fade + 1)), head, 0.02F, 0.55F, 0, Colors.fade(0xFFE8F2FF, fade), 1);
			canvas.billboard(Shape.SPARK, head.x, head.y, head.z, 2.6F * fade, time, Colors.fade(0xFFFFFFFF, fade), 1, 0, 0, 0);
		}
	}
}

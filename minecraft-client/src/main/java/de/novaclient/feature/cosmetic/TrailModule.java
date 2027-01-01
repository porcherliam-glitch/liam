package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class TrailModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Art", "Lichtband", "Schweif", "Funken", "Sterne", "Herzen");
	private final NumberSetting length = number("length", "Länge (Ticks)", 25, 10, 80, 5);
	private final NumberSetting thickness = number("thickness", "Dicke", 4, 1, 10, 1);
	private final ThemedColor color = themedColor();
	private final List<Vec3> points = new ArrayList<>();

	public TrailModule() {
		super("trail", "Player Trail", Category.COSMETICS, "Eine leuchtende Spur hinter dir.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		points.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		Vec3 feet = client.player.position();
		// A teleport starts a new trail.
		if (!points.isEmpty() && points.getLast().distanceToSqr(feet) > 16) {
			points.clear();
		}
		boolean moving = points.isEmpty() || points.getLast().distanceToSqr(feet) > 1.0E-4;
		points.add(feet);
		while (points.size() > length.asInt()) {
			points.removeFirst();
		}
		if (moving && type.index() >= 2) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			int tint = color.argb();
			float size = thickness.asFloat() / 4;
			Particles.Kind kind = switch (type.index()) {
				case 2 -> new Particles.Kind(Shape.SPARK).size(0.10F * size, 0.5F).spin(0.2F).color(Colors.mix(tint, 0xFFFFFFFF, 0.5F), tint);
				case 3 -> new Particles.Kind(Model3d.STAR_SMALL).size(0.06F * size, 0.4F).spin(0.3F).color(0xFFFFD65A, 0xFFFFB13D);
				default -> new Particles.Kind(Model3d.HEART_SMALL).size(0.06F * size, 0.4F).color(0xFFFF4D78, 0xFFFF6F98);
			};
			kind.life(length.asInt()).gravity(-0.001F).drag(0.90F);
			for (int i = 0; i < 2; i++) {
				kind.add(feet.x + random.nextGaussian() * 0.12, feet.y + 0.15 + random.nextDouble() * 0.9, feet.z + random.nextGaussian() * 0.12,
						random.nextGaussian() * 0.01, random.nextDouble() * 0.015, random.nextGaussian() * 0.01);
			}
		}
	}

	private int colorAt(float share) {
		return color.followsTheme().on() ? ThemeManager.accentWave(share * 4) : color.own().argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (points.size() < 2 || type.index() >= 2) {
			return;
		}
		// The newest point follows the player smoothly, the oldest one disappears smoothly.
		Vec3 now = client.player.getPosition(partialTick);
		int last = points.size() - 1;
		boolean band = type.index() == 0;
		float height = band ? thickness.asFloat() * 0.11F : 0;
		Vec3 previous = points.getFirst().lerp(points.get(1), partialTick);
		for (int i = 1; i <= last; i++) {
			Vec3 point = i == last ? now : points.get(i);
			float from = (i - 1F) / last;
			float to = (float) i / last;
			int fromColor = Colors.fade(colorAt(from), from * from);
			int toColor = Colors.fade(colorAt(to), to * to);
			if (point.distanceToSqr(previous) > 1.0E-5) {
				if (band) {
					// An upright veil of light with a bright upper and lower edge
					canvas.veil(previous.add(0, 0.08, 0), point.add(0, 0.08, 0), height, Colors.fade(fromColor, 0.45F), Colors.fade(toColor, 0.45F));
					canvas.ribbon(previous.add(0, 0.08, 0), point.add(0, 0.08, 0), 0.045F, 0.045F, fromColor, toColor, 1);
					canvas.ribbon(previous.add(0, 0.08 + height, 0), point.add(0, 0.08 + height, 0), 0.045F, 0.045F, fromColor, toColor, 1);
				} else {
					float width = thickness.asFloat() * 0.035F;
					canvas.ribbon(previous.add(0, 0.9, 0), point.add(0, 0.9, 0), width * from, width * to, fromColor, toColor, 1);
				}
			}
			previous = point;
		}
	}
}

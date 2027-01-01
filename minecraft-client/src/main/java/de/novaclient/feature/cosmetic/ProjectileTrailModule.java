package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Light behind pearls, arrows and everything else that is thrown or shot. */
public final class ProjectileTrailModule extends Module implements WorldEffect {
	private static final class Path {
		private final List<Vec3> points = new ArrayList<>();
		private boolean flying;
	}

	private final NumberSetting length = number("length", "Länge (Ticks)", 18, 4, 60, 2);
	private final NumberSetting width = number("width", "Dicke", 3, 1, 10, 1);
	private final BoolSetting sparks = bool("sparks", "Funken", true);
	private final ThemedColor color = themedColor();
	private final Map<Integer, Path> paths = new HashMap<>();

	public ProjectileTrailModule() {
		super("projectile_trail", "Pearl Particles", Category.COSMETICS, "Leuchtspur hinter Perlen, Pfeilen und Tränken.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		paths.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		paths.values().forEach(path -> path.flying = false);
		int tint = color.argb();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof Projectile) || entity.distanceToSqr(client.player) > 128 * 128) {
				continue;
			}
			Path path = paths.computeIfAbsent(entity.getId(), id -> new Path());
			Vec3 now = entity.position().add(0, entity.getBbHeight() / 2, 0);
			if (path.points.isEmpty() || path.points.getLast().distanceToSqr(now) > 1.0E-3) {
				path.points.add(now);
				path.flying = true;
				if (sparks.on()) {
					ThreadLocalRandom random = ThreadLocalRandom.current();
					new Particles.Kind(Shape.SPARK).size(0.09F, 0.5F).life(16).gravity(0.002F).drag(0.9F).spin(0.2F).color(Colors.mix(tint, 0xFFFFFFFF, 0.5F), tint)
							.add(now.x, now.y, now.z, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03);
				}
			}
		}
		paths.values().removeIf(path -> {
			if (!path.points.isEmpty() && (!path.flying || path.points.size() > length.asInt())) {
				path.points.removeFirst();
			}
			return path.points.isEmpty();
		});
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float thick = width.asFloat() * 0.028F;
		for (Path path : paths.values()) {
			int last = path.points.size() - 1;
			for (int i = 1; i <= last; i++) {
				float from = (i - 1F) / last;
				float to = (float) i / last;
				canvas.ribbon(path.points.get(i - 1), path.points.get(i), thick * from, thick * to, Colors.fade(colorAt(from), from), Colors.fade(colorAt(to), to), 0.9F);
			}
		}
	}

	private int colorAt(float share) {
		return color.followsTheme().on() ? ThemeManager.accentWave(share * 3) : color.own().argb();
	}
}

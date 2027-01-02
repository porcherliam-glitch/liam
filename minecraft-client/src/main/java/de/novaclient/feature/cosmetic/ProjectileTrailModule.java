package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.Sparkle;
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
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Light behind pearls, arrows and everything else that is thrown or shot. */
public final class ProjectileTrailModule extends Module implements WorldEffect {
	private static final class Path {
		private final List<Vec3> points = new ArrayList<>();
		private boolean flying;
		private boolean landed;
		private int color;
	}

	private final ModeSetting style = mode("style", "Spur", "Lichtband", "Doppelhelix", "Regenbogen", "Komet", "Nur Teilchen");
	private final ModeSetting sparkle = mode("sparkle", "Teilchen", Stream.concat(Stream.of("Keine"), Arrays.stream(Sparkle.names())).toArray(String[]::new));
	private final NumberSetting length = number("length", "Länge (Ticks)", 18, 4, 60, 2);
	private final NumberSetting width = number("width", "Dicke", 3, 1, 10, 1);
	private final BoolSetting impact = bool("impact", "Lichtblitz beim Einschlag", true);
	private final BoolSetting own = bool("own", "Nur deine eigenen", false);
	private final BoolSetting kinds = bool("kinds", "Farbe nach Geschoss (Perle, Pfeil, Trank)", false);
	private final ThemedColor color = themedColor();
	private final Map<Integer, Path> paths = new HashMap<>();

	public ProjectileTrailModule() {
		super("projectile_trail", "Pearl Particles", Category.COSMETICS, "Leuchtspur hinter Perlen, Pfeilen und Tränken: Lichtband, Doppelhelix, Komet und Teilchen, mit Lichtblitz beim Einschlag.");
		sparkle.set("Funken");
	}

	@Override
	protected void onDisable(Minecraft client) {
		paths.clear();
	}

	private int tint(Entity entity) {
		if (!kinds.on()) {
			return color.argb();
		}
		return entity instanceof ThrownEnderpearl ? 0xFF2BE0B0 : entity instanceof AbstractArrow ? 0xFFFFC857 : entity instanceof AbstractThrownPotion ? 0xFFFF6FC0 : entity instanceof FireworkRocketEntity ? 0xFFFF7A3D : 0xFF9FD0FF;
	}

	@Override
	public void onTick(Minecraft client) {
		paths.values().forEach(path -> path.flying = false);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Sparkle kind = Sparkle.of(sparkle.get());
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof Projectile projectile) || entity.distanceToSqr(client.player) > 128 * 128 || own.on() && projectile.getOwner() != client.player) {
				continue;
			}
			Path path = paths.computeIfAbsent(entity.getId(), id -> new Path());
			Vec3 now = entity.position().add(0, entity.getBbHeight() / 2, 0);
			path.color = tint(entity);
			if (path.points.isEmpty() || path.points.getLast().distanceToSqr(now) > 1.0E-3) {
				path.points.add(now);
				path.flying = true;
				path.landed = false;
				if (kind != null) {
					kind.kind(path.color, style.index() == 4 ? 0.8F : 0.55F).life(18).gravity(0.002F).drag(0.9F)
							.add(now.x, now.y, now.z, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03);
				}
			}
		}
		paths.values().removeIf(path -> {
			if (impact.on() && !path.flying && !path.landed && path.points.size() > 2) {
				path.landed = true;
				Vec3 at = path.points.getLast();
				int light = Colors.mix(path.color, 0xFFFFFFFF, 0.55F);
				new Particles.Kind(Shape.SPARK).size(0.13F, 0.5F).life(18).gravity(0.016F).drag(0.88F).tail(3).color(light, path.color).burst(at.x, at.y, at.z, 16, 0.26);
				new Particles.Kind(Shape.SHOCKWAVE).size(1.1F, 0).life(8).color(light, path.color).add(at.x, at.y, at.z, 0, 0, 0);
			}
			if (!path.points.isEmpty() && (!path.flying || path.points.size() > length.asInt())) {
				path.points.removeFirst();
			}
			return path.points.isEmpty();
		});
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (style.index() == 4) {
			return;
		}
		float thick = width.asFloat() * 0.028F * (style.index() == 3 ? 2.2F : 1);
		float time = AnimationManager.time();
		Vector3f right = canvas.right();
		Vector3f up = canvas.up();
		for (Path path : paths.values()) {
			int last = path.points.size() - 1;
			if (style.index() == 1) {
				for (int thread = 0; thread < 2; thread++) {
					Vec3 before = null;
					for (int i = 0; i <= last; i++) {
						Vec3 next = path.points.get(Math.min(last, i + 1));
						for (int step = 0; step < 3; step++) {
							float share = (i + step / 3F) / Math.max(1, last);
							float angle = (i + step / 3F) * 1.15F - time * 6 + thread * Mth.PI;
							float away = thick * 2.6F * Math.min(1, share * 2);
							Vec3 at = path.points.get(i).lerp(next, step / 3F).add((right.x * Mth.cos(angle) + up.x * Mth.sin(angle)) * away, (right.y * Mth.cos(angle) + up.y * Mth.sin(angle)) * away,
									(right.z * Mth.cos(angle) + up.z * Mth.sin(angle)) * away);
							if (before != null) {
								int tint = Colors.fade(thread == 0 ? path.color : Colors.mix(path.color, 0xFFFFFFFF, 0.5F), Math.min(1, share));
								canvas.ribbon(before, at, thick * 0.5F, thick * 0.5F, tint, tint, 1);
							}
							before = at;
						}
					}
				}
				continue;
			}
			for (int i = 1; i <= last; i++) {
				float from = (i - 1F) / last;
				float to = (float) i / last;
				canvas.ribbon(path.points.get(i - 1), path.points.get(i), thick * from, thick * to, Colors.fade(colorAt(path, from), from), Colors.fade(colorAt(path, to), to), 0.9F);
			}
			if (style.index() == 3 && last > 0) {
				Vec3 head = path.points.getLast();
				canvas.glow(head.x, head.y, head.z, thick * 5, path.color);
				canvas.billboard(Shape.SPARK, head.x, head.y, head.z, thick * 4, time * 2, 0xFFFFFFFF, 1, 0, 0, 0);
			}
		}
	}

	private int colorAt(Path path, float share) {
		return style.index() == 2 ? Colors.fromHsv(share * 0.8F - AnimationManager.time() * 0.5F, 0.75F, 1, 1) : kinds.on() || !color.followsTheme().on() ? path.color : ThemeManager.accentWave(share * 3);
	}
}

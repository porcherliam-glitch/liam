package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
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
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Lines of light that wander through the air, like signs of a strange language or pictures of stars. */
public final class LineGlyphsModule extends Module implements WorldEffect {
	private static final class Line {
		private final List<Vec3> points = new ArrayList<>();
		private final float seed = ThreadLocalRandom.current().nextFloat() * 10;
		private Direction way = Direction.UP;
		private Vec3 free = new Vec3(0, 1, 0);
		private int straight;
		private int age;
	}

	private final ModeSetting style = mode("style", "Art", "Rechte Winkel", "Weiche Schlangen", "Sternbilder", "Schwebende Runen", "Spiralen");
	private final NumberSetting count = number("count", "Anzahl", 24, 2, 60, 2);
	private final NumberSetting range = number("range", "Umkreis", 7, 4, 20, 1);
	private final NumberSetting length = number("length", "Länge", 16, 4, 40, 2);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 20, 300, 10);
	private final NumberSetting width = number("width", "Dicke (%)", 100, 30, 300, 10);
	private final BoolSetting fights = bool("fights", "Nur im Kampf", false);
	private final ThemedColor color = themedColor();
	private final List<Line> lines = new ArrayList<>();

	public LineGlyphsModule() {
		super("line_glyphs", "Line Glyphs", Category.COSMETICS, "Leuchtende Linien um dich: Zeichen mit rechten Winkeln, Schlangen, Spiralen, Sternbilder oder Runen.");
		length.showIf(() -> style.index() != 2 && style.index() != 3);
	}

	@Override
	protected void onDisable(Minecraft client) {
		lines.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Vec3 center = client.player.position();
		boolean wanted = !fights.on() || Combat.target() != null;
		while (wanted && lines.size() < count.asInt()) {
			Line line = new Line();
			double angle = random.nextDouble(Math.PI * 2);
			double away = 2.5 + random.nextDouble(range.get());
			line.points.add(new Vec3(center.x + Math.cos(angle) * away, center.y + random.nextDouble(0.3, 4.5), center.z + Math.sin(angle) * away));
			line.free = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.5, random.nextGaussian()).normalize();
			lines.add(line);
		}
		double step = 0.16 * speed.get() / 100;
		for (Line line : lines) {
			line.age++;
			Vec3 last = line.points.getLast();
			switch (style.index()) {
				case 1 -> {
					line.free = line.free.add(new Vec3(random.nextGaussian(), random.nextGaussian() * 0.7, random.nextGaussian()).scale(0.28)).normalize();
					line.points.add(last.add(line.free.scale(step)));
				}
				case 2, 3 -> {
					// Stars and runes only drift
					line.points.set(line.points.size() - 1, last.add(Math.sin(line.age * 0.05 + line.seed) * 0.006, 0.006 * speed.get() / 100, Math.cos(line.age * 0.05 + line.seed) * 0.006));
					continue;
				}
				case 4 -> {
					float turn = line.age * 0.42F + line.seed;
					line.points.add(last.add(Mth.cos(turn) * step * 1.2, step * 0.55, Mth.sin(turn) * step * 1.2));
				}
				default -> {
					if (--line.straight <= 0) {
						Direction next = Direction.getRandom(client.player.getRandom());
						line.way = next.getAxis() == line.way.getAxis() ? line.way.getClockWise(Direction.Axis.X == line.way.getAxis() ? Direction.Axis.Y : Direction.Axis.X) : next;
						line.straight = random.nextInt(2, 6);
					}
					line.points.add(last.add(Vec3.atLowerCornerOf(line.way.getUnitVec3i()).scale(step)));
				}
			}
			while (line.points.size() > length.asInt()) {
				line.points.removeFirst();
			}
		}
		lines.removeIf(line -> line.age > 120 || line.points.getLast().distanceTo(center) > range.get() + 6);
	}

	private int tint(float phase) {
		return color.followsTheme().on() ? ThemeManager.accentWave(phase) : color.own().argb();
	}

	private static float fade(Line line) {
		return Mth.clamp(Math.min(line.age / 12F, (120 - line.age) / 20F), 0, 1);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float thick = 0.034F * width.asFloat() / 100;
		if (style.index() == 2) {
			constellations(canvas, thick);
			return;
		}
		for (Line line : lines) {
			float fade = fade(line);
			if (style.index() == 3) {
				Vec3 at = line.points.getLast();
				float size = (0.30F + 0.10F * Mth.sin(line.seed * 3)) * width.asFloat() / 100;
				canvas.billboard(Shape.RUNE, at.x, at.y, at.z, size, 0, Colors.fade(tint(line.seed), fade * 0.9F), 1, 0, 0, line.age * 0.04F + line.seed);
				canvas.glow(at.x, at.y, at.z, size * 1.2F, Colors.fade(tint(line.seed), fade * 0.35F));
				continue;
			}
			int last = line.points.size() - 1;
			for (int i = 1; i <= last; i++) {
				float share = (float) i / last;
				int tint = tint(share * 2 + line.age * 0.03F);
				Vec3 from = line.points.get(i - 1);
				Vec3 to = i == last ? from.lerp(line.points.get(i), partialTick) : line.points.get(i);
				canvas.ribbon(from, to, thick, thick, Colors.fade(tint, fade * share), Colors.fade(tint, fade * share), 0.9F);
				if (i == last) {
					canvas.glow(to.x, to.y, to.z, thick * 10, Colors.fade(tint, fade));
					canvas.billboard(Shape.SPARK, to.x, to.y, to.z, thick * 5, line.age * 0.1F, Colors.fade(0xFFFFFFFF, fade), 1, 0, 0, 0);
				}
			}
		}
	}

	/** Every star is joined with its two nearest neighbors. */
	private void constellations(WorldCanvas canvas, float thick) {
		float time = AnimationManager.time();
		for (Line line : lines) {
			Vec3 at = line.points.getLast();
			float fade = fade(line);
			float twinkle = 0.7F + 0.3F * Mth.sin(time * 3 + line.seed * 4);
			int tint = tint(line.seed);
			canvas.billboard(Shape.SPARK, at.x, at.y, at.z, thick * 9 * twinkle, line.seed, Colors.fade(0xFFFFFFFF, fade), 1, 0, 0, 0);
			canvas.glow(at.x, at.y, at.z, thick * 12, Colors.fade(tint, fade * 0.7F));
			Line first = null;
			Line second = null;
			double one = 3.4 * 3.4;
			double two = one;
			for (Line other : lines) {
				if (other == line) {
					continue;
				}
				double away = other.points.getLast().distanceToSqr(at);
				if (away < one) {
					second = first;
					two = one;
					first = other;
					one = away;
				} else if (away < two) {
					second = other;
					two = away;
				}
			}
			for (Line other : new Line[] {first, second}) {
				if (other != null) {
					int from = Colors.fade(tint, fade * 0.65F);
					canvas.ribbon(at, other.points.getLast(), thick * 0.45F, thick * 0.45F, from, Colors.fade(tint(other.seed), fade(other) * 0.65F), 1);
				}
			}
		}
	}
}

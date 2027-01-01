package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Lines of light that wander through the air and turn at right angles, like signs of a strange language. */
public final class LineGlyphsModule extends Module implements WorldEffect {
	private static final class Line {
		private final List<Vec3> points = new ArrayList<>();
		private Direction way = Direction.UP;
		private int straight;
		private int age;
	}

	private final NumberSetting count = number("count", "Anzahl", 24, 2, 60, 2);
	private final NumberSetting range = number("range", "Umkreis", 7, 4, 20, 1);
	private final NumberSetting length = number("length", "Länge", 16, 4, 40, 2);
	private final ThemedColor color = themedColor();
	private final List<Line> lines = new ArrayList<>();

	public LineGlyphsModule() {
		super("line_glyphs", "Line Glyphs", Category.COSMETICS, "Leuchtende Linien zeichnen Zeichen in die Luft um dich.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		lines.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Vec3 center = client.player.position();
		while (lines.size() < count.asInt()) {
			Line line = new Line();
			double angle = random.nextDouble(Math.PI * 2);
			double away = 2.5 + random.nextDouble(range.get());
			line.points.add(new Vec3(center.x + Math.cos(angle) * away, center.y + random.nextDouble(0.3, 4.5), center.z + Math.sin(angle) * away));
			lines.add(line);
		}
		for (Line line : lines) {
			line.age++;
			if (--line.straight <= 0) {
				Direction next = Direction.getRandom(client.player.getRandom());
				line.way = next.getAxis() == line.way.getAxis() ? line.way.getClockWise(Direction.Axis.X == line.way.getAxis() ? Direction.Axis.Y : Direction.Axis.X) : next;
				line.straight = random.nextInt(2, 6);
			}
			Vec3 last = line.points.getLast();
			line.points.add(last.add(Vec3.atLowerCornerOf(line.way.getUnitVec3i()).scale(0.16)));
			if (line.points.size() > length.asInt()) {
				line.points.removeFirst();
			}
		}
		lines.removeIf(line -> line.age > 120 || line.points.getLast().distanceTo(center) > range.get() + 6);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Line line : lines) {
			float fade = Mth.clamp(Math.min(line.age / 12F, (120 - line.age) / 20F), 0, 1);
			int last = line.points.size() - 1;
			for (int i = 1; i <= last; i++) {
				float share = (float) i / last;
				int tint = color.followsTheme().on() ? ThemeManager.accentWave(share * 2 + line.age * 0.03F) : color.own().argb();
				Vec3 from = line.points.get(i - 1);
				Vec3 to = i == last ? from.lerp(line.points.get(i), partialTick) : line.points.get(i);
				canvas.ribbon(from, to, 0.024F, 0.024F, Colors.fade(tint, fade * share), Colors.fade(tint, fade * share), 0.9F);
				if (i == last) {
					canvas.glow(to.x, to.y, to.z, 0.24F, Colors.fade(tint, fade));
				}
			}
		}
	}
}

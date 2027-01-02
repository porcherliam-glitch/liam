package de.novaclient.feature.cosmetic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ThreadLocalRandom;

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
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Every hit cuts through the air like in an anime. */
public final class SlashFxModule extends Module implements WorldEffect {
	private record Slash(LivingEntity target, Vec3 place, Vec3 way, float start, float angle, float size, boolean critical, float seed, int color) {
	}

	private final ModeSetting form = mode("form", "Form", "Ein Schnitt", "Kreuz", "Drei Klauen", "Wirbel", "Wechselt ab", "Stern aus Schnitten", "Schwertwelle fliegt weiter", "Kreisschnitt am Boden");
	private final ModeSetting element = mode("element", "Element", "Licht", "Feuer", "Blitz", "Eis", "Schatten", "Regenbogen", "Kirschblüte", "Gift", "Gold");
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final NumberSetting length = number("length", "Dauer (%)", 100, 40, 400, 10);
	private final BoolSetting cracks = bool("cracks", "Risse im Boden bei kritischen Treffern", true);
	private final BoolSetting sparks = bool("sparks", "Splitter fliegen mit", true);
	private final BoolSetting critical = bool("critical", "Nur bei kritischen Treffern", false);
	private final ThemedColor color = themedColor();
	private final Deque<Slash> slashes = new ArrayDeque<>();
	private int count;

	public SlashFxModule() {
		super("slash_fx", "Slash FX", Category.COSMETICS, "Leuchtende Schnitte durch die Luft bei jedem Treffer: neun Elemente von Feuer bis Kirschblüte, acht Formen, auch als fliegende Schwertwelle.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		slashes.clear();
	}

	private float seconds() {
		return 0.42F * length.asFloat() / 100;
	}

	public void onHit(LivingEntity target, boolean wasCritical) {
		if (!isEnabled() || critical.on() && !wasCritical) {
			return;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		float now = AnimationManager.time();
		float big = (0.75F + target.getBbHeight() * 0.42F) * size.asFloat() / 100 * (wasCritical ? 1.3F : 1);
		float angle = random.nextFloat() * Mth.TWO_PI;
		Vec3 middle = target.getBoundingBox().getCenter();
		int kind = form.index() == 4 ? new int[] {0, 1, 2, 3, 5, 6}[count % 6] : form.index();
		Vec3 look = Minecraft.getInstance().player.getLookAngle().multiply(1, 0, 1).normalize();
		switch (kind) {
			case 1 -> {
				add(target, middle, now, angle, big, wasCritical);
				add(target, middle, now + 0.06F, angle + Mth.HALF_PI, big, false);
			}
			case 2 -> {
				for (int i = -1; i <= 1; i++) {
					add(target, middle, now + (i + 1) * 0.035F, angle + i * 0.10F, big * (1 - 0.22F * (i + 1)), wasCritical && i == -1);
				}
			}
			case 3 -> {
				for (int i = 0; i < 4; i++) {
					add(target, middle, now + i * 0.05F, angle + i * Mth.HALF_PI * 1.15F, big * (0.8F + 0.12F * i), wasCritical && i == 0);
				}
			}
			case 5 -> {
				for (int i = 0; i < 5; i++) {
					add(target, middle, now + i * 0.045F, angle + i * Mth.TWO_PI * 2 / 5, big, wasCritical && i == 0);
				}
			}
			case 6 -> {
				// Tilted a little, flies on behind the opponent
				slashes.add(new Slash(target, middle, look, now, (random.nextFloat() - 0.5F) * 0.5F, big * 1.25F, wasCritical, random.nextFloat(), tint(0)));
				add(target, middle, now, angle, big * 0.8F, false);
			}
			case 7 -> {
				slashes.add(new Slash(target, target.position().add(0, 0.12, 0), new Vec3(0, 1, 0), now, angle, big * 1.5F, wasCritical, random.nextFloat(), tint(0)));
				add(target, middle, now, angle, big * 0.8F, false);
			}
			default -> add(target, middle, now, angle, big, wasCritical);
		}
		count++;
		if (sparks.on()) {
			int main = tint(0);
			Sparkle kindOf = switch (element.index()) {
				case 1 -> Sparkle.FLAMES;
				case 2 -> Sparkle.BOLTS;
				case 3 -> Sparkle.SNOW;
				case 4 -> Sparkle.SOULS;
				case 5 -> Sparkle.RAINBOW;
				case 6 -> Sparkle.PETALS;
				case 7 -> Sparkle.BUBBLES;
				default -> Sparkle.SPARKS;
			};
			kindOf.kind(main, 0.85F * big).life(18).tail(2).burst(middle.x, middle.y, middle.z, wasCritical ? 18 : 10, 0.34);
		}
	}

	private int tint(int number) {
		return switch (element.index()) {
			case 1 -> 0xFFFF7A1E;
			case 3 -> Colors.mix(color.argb(), 0xFF9FE8FF, 0.65F);
			case 5 -> Colors.fromHsv((AnimationManager.time() * 0.35F + number * 0.17F) % 1, 0.80F, 1, 1);
			case 6 -> 0xFFFF7FB4;
			case 7 -> 0xFF86FF4A;
			case 8 -> 0xFFFFC23D;
			default -> color.argb();
		};
	}

	private void add(LivingEntity target, Vec3 place, float start, float angle, float big, boolean wasCritical) {
		if (slashes.size() > 24) {
			slashes.removeFirst();
		}
		slashes.add(new Slash(target, place, null, start, angle, big, wasCritical, ThreadLocalRandom.current().nextFloat(), tint(slashes.size())));
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float now = AnimationManager.time();
		slashes.removeIf(slash -> now - slash.start > seconds() * 2.6F);
		float glow = element.index() == 4 ? 0 : 1;
		int pattern = element.index() < 5 ? element.index() : 0;
		for (Slash slash : slashes) {
			float t = (now - slash.start) / seconds();
			if (t < 0) {
				continue;
			}
			int argb = slash.color;
			if (slash.way != null && t < 1.6F) {
				fly(canvas, slash, t / 1.6F, argb, pattern);
			} else if (slash.way == null && t < 1) {
				Vec3 at = slash.target.isAlive() ? slash.target.getPosition(partialTick).add(0, slash.target.getBbHeight() / 2, 0) : slash.place;
				// In front of the body, or half of it would hide inside
				Vec3 way = canvas.camera().subtract(at);
				at = at.add(way.normalize().scale(Math.min(0.7 * slash.target.getBbWidth() + 0.15, way.length() * 0.5)));
				canvas.front(Shape.SLASH, at.x, at.y, at.z, slash.size * (0.85F + 0.3F * t), slash.angle + 0.35F * t, argb, glow, t, pattern, slash.seed, 0.45F);
				if (t < 0.35F) {
					canvas.billboard(Shape.GLOW, at.x, at.y, at.z, slash.size * 0.55F, 0, Colors.fade(argb, 0.7F * (1 - t / 0.35F)), 1, 0.8F, 0, 0);
				}
			}
			if (slash.critical && cracks.on()) {
				float age = t / 2.6F;
				float fade = Mth.clamp((1 - age) * 2, 0, 1);
				canvas.ground(Shape.CRACKS, slash.place.x, floor(slash) + 0.03, slash.place.z, slash.size * 1.5F, slash.angle, Colors.fade(argb, fade), 0.7F, 1 - (1 - Math.min(1, t * 1.6F)) * (1 - Math.min(1, t * 1.6F)), 0, slash.seed);
			}
		}
	}

	private static double floor(Slash slash) {
		return slash.target.onGround() ? slash.target.getY() : slash.place.y - slash.target.getBbHeight() / 2;
	}

	/** A half moon of light that flies through the opponent, or a circle that opens on the ground. */
	private void fly(WorldCanvas canvas, Slash slash, float t, int argb, int pattern) {
		if (slash.way.y > 0.5) {
			float open = 1 - (1 - t) * (1 - t);
			canvas.ground(Shape.SHOCKWAVE, slash.place.x, slash.place.y, slash.place.z, slash.size * 1.9F, 0, Colors.fade(argb, 1 - t), 1, 0.2F + 0.75F * open, 0, slash.seed * 9);
			canvas.ground(Shape.ARC, slash.place.x, slash.place.y + 0.02, slash.place.z, slash.size * 1.5F, slash.angle + t * 5, Colors.fade(Colors.mix(argb, 0xFFFFFFFF, 0.5F), 1 - t), 1, 0.86F, 0.10F, Math.min(1, t * 1.6F));
			return;
		}
		Vec3 at = slash.place.add(slash.way.scale(-0.8 + 6.5 * t));
		float fade = Mth.clamp(t * 8, 0, 1) * Mth.clamp((1 - t) * 2.2F, 0, 1);
		Vec3 side = new Vec3(-slash.way.z, slash.angle, slash.way.x);
		Vec3 before = null;
		float wide = slash.size * (0.9F + 0.5F * t);
		for (int i = 0; i <= 16; i++) {
			float s = i / 8F - 1;
			// Bent backwards at both ends like a moon
			Vec3 point = at.add(side.scale(s * wide)).add(slash.way.scale(-0.55 * s * s * wide));
			if (before != null) {
				float middle = 1 - Math.abs(s - 0.0625F);
				int tint = Colors.fade(argb, fade * (0.25F + 0.75F * middle));
				canvas.ribbon(before, point, 0.34F * middle * slash.size, 0.34F * middle * slash.size, Colors.fade(tint, 0.5F), Colors.fade(tint, 0.5F), pattern == 4 ? 0.2F : 1);
				canvas.ribbon(before, point, 0.10F * middle * slash.size, 0.10F * middle * slash.size, Colors.mix(tint, Colors.fade(0xFFFFFFFF, fade), 0.6F), Colors.mix(tint, Colors.fade(0xFFFFFFFF, fade), 0.6F), 1);
			}
			before = point;
		}
	}
}

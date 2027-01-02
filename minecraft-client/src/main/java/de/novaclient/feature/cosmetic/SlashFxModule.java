package de.novaclient.feature.cosmetic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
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
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Every hit cuts through the air like in an anime. */
public final class SlashFxModule extends Module implements WorldEffect {
	private record Slash(LivingEntity target, Vec3 place, float start, float angle, float size, boolean critical, float seed) {
	}

	private final ModeSetting form = mode("form", "Form", "Ein Schnitt", "Kreuz", "Drei Klauen", "Wirbel", "Wechselt ab");
	private final ModeSetting element = mode("element", "Element", "Licht", "Feuer", "Blitz", "Eis", "Schatten");
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final NumberSetting length = number("length", "Dauer (%)", 100, 40, 400, 10);
	private final BoolSetting cracks = bool("cracks", "Risse im Boden bei kritischen Treffern", true);
	private final BoolSetting sparks = bool("sparks", "Splitter fliegen mit", true);
	private final BoolSetting critical = bool("critical", "Nur bei kritischen Treffern", false);
	private final ThemedColor color = themedColor();
	private final Deque<Slash> slashes = new ArrayDeque<>();
	private int count;

	public SlashFxModule() {
		super("slash_fx", "Slash FX", Category.COSMETICS, "Leuchtende Schnitte durch die Luft bei jedem Treffer: Licht, Feuer, Blitz, Eis oder Schatten.");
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
		int kind = form.index() == 4 ? count % 4 : form.index();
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
			default -> add(target, middle, now, angle, big, wasCritical);
		}
		count++;
		if (sparks.on()) {
			int main = tint();
			new Particles.Kind(Shape.SPARK).size(0.16F * big, 0.5F).life(14).gravity(0.01F).drag(0.86F).spin(0.3F).color(Colors.mix(main, 0xFFFFFFFF, 0.6F), main)
					.burst(middle.x, middle.y, middle.z, wasCritical ? 22 : 12, 0.38);
		}
	}

	private int tint() {
		return switch (element.index()) {
			case 1 -> 0xFFFF7A1E;
			case 3 -> Colors.mix(color.argb(), 0xFF9FE8FF, 0.65F);
			default -> color.argb();
		};
	}

	private void add(LivingEntity target, Vec3 place, float start, float angle, float big, boolean wasCritical) {
		if (slashes.size() > 24) {
			slashes.removeFirst();
		}
		slashes.add(new Slash(target, place, start, angle, big, wasCritical, ThreadLocalRandom.current().nextFloat()));
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float now = AnimationManager.time();
		slashes.removeIf(slash -> now - slash.start > seconds() * 2.6F);
		int argb = tint();
		float glow = element.index() == 4 ? 0 : 1;
		for (Slash slash : slashes) {
			float t = (now - slash.start) / seconds();
			if (t < 0) {
				continue;
			}
			if (t < 1) {
				Vec3 at = slash.target.isAlive() ? slash.target.getPosition(partialTick).add(0, slash.target.getBbHeight() / 2, 0) : slash.place;
				// In front of the body, or half of it would hide inside
				Vec3 way = canvas.camera().subtract(at);
				at = at.add(way.normalize().scale(Math.min(0.7 * slash.target.getBbWidth() + 0.15, way.length() * 0.5)));
				canvas.front(Shape.SLASH, at.x, at.y, at.z, slash.size * (0.85F + 0.3F * t), slash.angle + 0.35F * t, argb, glow, t, element.index(), slash.seed, 0.45F);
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
}

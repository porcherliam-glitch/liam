package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Shows lost health as numbers that jump out of the creature. */
public final class DamageNumbersModule extends Module implements WorldEffect {
	private static final int LIFETIME = 26;
	private static final double RANGE = 32;

	private static final class Number {
		private final String text;
		private final int color;
		private final float size;
		private final double x;
		private final double y;
		private final double z;
		private final double speedX;
		private final double speedZ;
		private int age;

		private Number(String text, int color, float size, double x, double y, double z, double speedX, double speedZ) {
			this.text = text;
			this.color = color;
			this.size = size;
			this.x = x;
			this.y = y;
			this.z = z;
			this.speedX = speedX;
			this.speedZ = speedZ;
		}
	}

	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 250, 10);
	private final BoolSetting hearts = bool("hearts", "In Herzen statt Punkten", false);
	private final BoolSetting healing = bool("healing", "Heilung in Grün", true);
	private final ThemedColor color = themedColor();
	private final Map<LivingEntity, Float> lastHealth = new HashMap<>();
	private final List<Number> numbers = new ArrayList<>();

	public DamageNumbersModule() {
		super("damage_numbers", "Damage Markers", Category.COSMETICS, "Zahlen zeigen, wie viel Schaden ein Treffer macht.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		lastHealth.clear();
		numbers.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		numbers.removeIf(number -> ++number.age >= LIFETIME);
		lastHealth.keySet().removeIf(entity -> entity.isRemoved() || entity.level() != client.level);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || entity == client.player || entity instanceof ArmorStand
					|| entity.distanceToSqr(client.player) > RANGE * RANGE) {
				continue;
			}
			float now = Math.max(0, living.getHealth()) + living.getAbsorptionAmount();
			Float before = lastHealth.put(living, now);
			if (before == null || Math.abs(before - now) < 0.05F) {
				continue;
			}
			if (now < before) {
				add(living, before - now, false);
			} else if (healing.on()) {
				add(living, now - before, true);
			}
		}
	}

	private void add(LivingEntity entity, float amount, boolean heal) {
		float shown = hearts.on() ? amount / 2 : amount;
		String text = (heal ? "+" : "") + (shown == Math.round(shown) ? String.valueOf(Math.round(shown)) : String.format(Locale.ROOT, "%.1f", shown));
		float strength = Mth.clamp(amount / 12, 0, 1);
		int tint = heal ? ThemeManager.SUCCESS : Colors.mix(color.argb(), 0xFFFFFFFF, 0.45F - 0.35F * strength);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		double angle = random.nextDouble() * Math.PI * 2;
		numbers.add(new Number(text, tint, (0.26F + 0.18F * strength) * size.asFloat() / 100,
				entity.getX() + (random.nextDouble() - 0.5) * 0.5, entity.getY() + entity.getBbHeight() * 0.85, entity.getZ() + (random.nextDouble() - 0.5) * 0.5,
				Math.cos(angle) * 0.035, Math.sin(angle) * 0.035));
	}

	/** For the test. */
	public int shown() {
		return numbers.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Number number : numbers) {
			float age = number.age + partialTick;
			float progress = age / LIFETIME;
			// Jumps out a little too large, then floats and fades.
			float pop = age < 3 ? 1.5F * age / 3 : 1 + 0.5F * Math.max(0, 1 - (age - 3) / 3);
			float fade = Mth.clamp((1 - progress) * 2.5F, 0, 1);
			double rise = 0.9 * (1 - Math.pow(1 - progress, 2.5));
			canvas.text(UiFont.SEMIBOLD, number.text, number.x + number.speedX * age, number.y + rise, number.z + number.speedZ * age,
					number.size * pop, 0, 0, Colors.fade(number.color, fade), true);
		}
	}
}

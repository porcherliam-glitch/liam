package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Shows lost health as numbers that jump out of the creature. */
public final class DamageNumbersModule extends Module implements WorldEffect {
	private static final double RANGE = 32;

	private static final class Number {
		private final LivingEntity owner;
		private float amount;
		private final boolean heal;
		private boolean critical;
		private double x;
		private double y;
		private double z;
		private double speedX;
		private double speedY;
		private double speedZ;
		private int age;

		private Number(LivingEntity owner, boolean heal) {
			this.owner = owner;
			this.heal = heal;
		}
	}

	private final ModeSetting style = mode("style", "Bewegung", "Springt heraus", "Steigt auf", "Fällt und hüpft", "Bleibt am Gegner (Summe)");
	private final ModeSetting form = mode("form", "Aussehen", "Zahl mit Rand", "Plakette", "Zahl mit Herz");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 250, 10);
	private final NumberSetting time = number("time", "Dauer (Ticks)", 28, 12, 80, 2);
	private final BoolSetting hearts = bool("hearts", "In Herzen statt Punkten", false);
	private final BoolSetting healing = bool("healing", "Heilung in Grün", true);
	private final BoolSetting critical = bool("critical", "Kritische Treffer in Gold mit Stern", true);
	private final BoolSetting self = bool("self", "Auch Schaden an dir (Außenansicht)", false);
	private final ThemedColor color = themedColor();
	private final Map<LivingEntity, Float> lastHealth = new HashMap<>();
	private final List<Number> numbers = new ArrayList<>();
	private int criticalTicks;

	public DamageNumbersModule() {
		super("damage_numbers", "Damage Markers", Category.COSMETICS, "Zahlen zeigen, wie viel Schaden ein Treffer macht, kritische in Gold, auf Wunsch zusammengezählt.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		lastHealth.clear();
		numbers.clear();
	}

	/** Called for your own hits, so that the number of a critical one can look different. */
	public void onHit(boolean wasCritical) {
		criticalTicks = wasCritical ? 4 : criticalTicks;
	}

	@Override
	public void onTick(Minecraft client) {
		criticalTicks--;
		for (Number number : numbers) {
			number.age++;
			number.x += number.speedX;
			number.y += number.speedY;
			number.z += number.speedZ;
			if (style.index() == 2) {
				number.speedY -= 0.035;
				double floor = number.owner.getY() + 0.15;
				if (number.y < floor && number.speedY < 0) {
					number.y = floor;
					number.speedY *= -0.42;
					number.speedX *= 0.6;
					number.speedZ *= 0.6;
				}
			}
		}
		numbers.removeIf(number -> number.age >= time.asInt());
		lastHealth.keySet().removeIf(entity -> entity.isRemoved() || entity.level() != client.level);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || entity == client.player && (!self.on() || client.options.getCameraType().isFirstPerson()) || entity instanceof ArmorStand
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
		boolean golden = !heal && critical.on() && criticalTicks > 0 && entity == Combat.target();
		if (style.index() == 3) {
			// One number per opponent that counts up as long as the hits go on
			for (Number number : numbers) {
				if (number.owner == entity && number.heal == heal) {
					number.amount += amount;
					number.critical |= golden;
					number.age = 0;
					return;
				}
			}
		}
		Number number = new Number(entity, heal);
		number.amount = amount;
		number.critical = golden;
		ThreadLocalRandom random = ThreadLocalRandom.current();
		double angle = random.nextDouble() * Math.PI * 2;
		number.x = entity.getX() + (random.nextDouble() - 0.5) * 0.5;
		number.y = entity.getY() + entity.getBbHeight() * 0.85;
		number.z = entity.getZ() + (random.nextDouble() - 0.5) * 0.5;
		double out = style.index() == 2 ? 0.07 : style.index() == 0 ? 0.035 : 0;
		number.speedX = Math.cos(angle) * out;
		number.speedZ = Math.sin(angle) * out;
		number.speedY = style.index() == 2 ? 0.26 : 0;
		numbers.add(number);
	}

	private int tint(Number number) {
		float strength = Mth.clamp(number.amount / 12, 0, 1);
		return number.heal ? ThemeManager.SUCCESS : number.critical ? 0xFFFFCF4A : Colors.mix(color.argb(), 0xFFFFFFFF, 0.45F - 0.35F * strength);
	}

	private String text(Number number) {
		float shown = hearts.on() ? number.amount / 2 : number.amount;
		return (number.heal ? "+" : "") + (Math.abs(shown - Math.round(shown)) < 0.05F ? String.valueOf(Math.round(shown)) : String.format(Locale.GERMANY, "%.1f", shown));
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
			float progress = Math.min(1, age / time.asFloat());
			// Jumps out a little too large, then floats and fades.
			float pop = age < 3 ? 1.5F * age / 3 : 1 + 0.5F * Math.max(0, 1 - (age - 3) / 3);
			if (style.index() == 3) {
				pop = 1 + 0.35F * Math.max(0, 1 - age / 4);
			}
			float fade = Mth.clamp((1 - progress) * 2.5F, 0, 1);
			double x = number.x + number.speedX * partialTick;
			double y = number.y + number.speedY * partialTick + (style.index() < 2 ? (style.index() == 1 ? 1.5 : 0.9) * (1 - Math.pow(1 - progress, 2.5)) : 0);
			double z = number.z + number.speedZ * partialTick;
			if (style.index() == 3) {
				Vec3 at = number.owner.getPosition(partialTick);
				x = at.x;
				y = at.y + number.owner.getBbHeight() + 0.95;
				z = at.z;
			}
			float strength = Mth.clamp(number.amount / 12, 0, 1);
			float big = (0.26F + 0.18F * strength) * size.asFloat() / 100 * pop * (number.critical ? 1.2F : 1);
			int tint = Colors.fade(tint(number), fade);
			String text = text(number);
			float width = UiFont.SEMIBOLD.width(text, 1) * big;
			if (number.critical) {
				canvas.billboard(Shape.STAR, x, y, z, big * 1.5F, age * 0.05F, Colors.fade(0xFFFF9A2E, fade * 0.42F), 1, 0, 0, 0);
			}
			if (form.index() == 1) {
				canvas.plate(x, y, z, 0, 0, width + big * 1.1F, big * 1.75F, big * 0.5F, Colors.fade(tint, 0.65F));
				canvas.plate(x, y, z, 0, 0, width + big * 1.0F, big * 1.65F, big * 0.46F, Colors.fade(0xFF0B0C14, fade * 0.88F));
			}
			canvas.text(UiFont.SEMIBOLD, text, x, y, z, big, 0, 0, tint, true);
			if (form.index() == 2) {
				Vector3f right = canvas.right();
				float aside = width / 2 + big * 0.55F;
				canvas.billboard(Shape.HEART, x + right.x * aside, y + right.y * aside, z + right.z * aside, big * 0.48F, 0, Colors.fade(number.heal ? ThemeManager.SUCCESS : 0xFFFF4D6A, fade), 0.5F, 0, 0, 0);
			}
		}
	}
}

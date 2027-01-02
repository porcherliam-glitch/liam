package de.novaclient.feature.cosmetic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import de.novaclient.fx.Body;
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
import net.minecraft.world.phys.Vec3;

public final class TrailModule extends Module implements WorldEffect {
	private static final String[] LIGHTS = {"Lichtband", "Schweif", "Regenbogen-Band", "Doppelhelix", "Blitz", "Leuchtende Schritte", "Flammen am Boden"};

	private record Step(Vec3 place, float yaw, boolean left, long time) {
	}

	private final ModeSetting type = mode("type", "Art", Stream.concat(Arrays.stream(LIGHTS), Arrays.stream(Sparkle.names())).toArray(String[]::new));
	private final NumberSetting length = number("length", "Länge (Ticks)", 25, 10, 80, 5);
	private final NumberSetting thickness = number("thickness", "Dicke", 4, 1, 10, 1);
	private final NumberSetting amount = number("amount", "Menge der Teilchen", 2, 1, 8, 1);
	private final ModeSetting when = mode("when", "Wann", "Immer", "Beim Sprinten", "Beim Fliegen mit Elytra", "In der Luft");
	private final BoolSetting first = bool("first", "Auch in der Ich-Ansicht", true);
	private final ThemedColor color = themedColor();
	private final List<Vec3> points = new ArrayList<>();
	private final Deque<Step> steps = new ArrayDeque<>();
	private Vec3 lastStep;
	private boolean left;

	public TrailModule() {
		super("trail", "Player Trail", Category.COSMETICS, "Eine leuchtende Spur hinter dir: Lichtband, Doppelhelix, Blitz, leuchtende Schritte oder 19 Arten von Teilchen.");
		amount.showIf(() -> type.index() >= LIGHTS.length);
	}

	@Override
	protected void onDisable(Minecraft client) {
		points.clear();
		steps.clear();
	}

	private boolean wanted(Minecraft client) {
		if (!first.on() && client.options.getCameraType().isFirstPerson()) {
			return false;
		}
		return switch (when.index()) {
			case 1 -> client.player.isSprinting();
			case 2 -> client.player.isFallFlying();
			case 3 -> !client.player.onGround();
			default -> true;
		};
	}

	@Override
	public void onTick(Minecraft client) {
		Vec3 feet = client.player.position();
		// A teleport starts a new trail.
		if (!points.isEmpty() && points.getLast().distanceToSqr(feet) > 16) {
			points.clear();
		}
		boolean shown = wanted(client);
		boolean moving = points.isEmpty() || points.getLast().distanceToSqr(feet) > 1.0E-4;
		if (shown) {
			points.add(feet);
		} else if (!points.isEmpty()) {
			points.removeFirst();
		}
		while (points.size() > length.asInt()) {
			points.removeFirst();
		}
		long now = client.level.getGameTime();
		steps.removeIf(step -> now - step.time > length.asInt() * 3L);
		if (!moving || !shown) {
			return;
		}
		int tint = color.argb();
		float size = thickness.asFloat() / 4;
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (type.index() == 5 && client.player.onGround() && (lastStep == null || lastStep.distanceTo(feet) > 0.85)) {
			left = !left;
			double yaw = Math.toRadians(client.player.yBodyRot);
			double aside = left ? 0.14 : -0.14;
			steps.add(new Step(feet.add(Math.cos(yaw) * aside, 0.025, Math.sin(yaw) * aside), (float) yaw, left, now));
			lastStep = feet;
		} else if (type.index() == 6) {
			double floor = client.player.onGround() ? feet.y : Particles.ground(feet.x, feet.y + 0.2, feet.z);
			if (feet.y - floor < 3) {
				new Particles.Kind(Shape.FLAME).size(0.24F * size, 0.5F).life(length.asInt()).gravity(-0.0012F).drag(0.8F).color(0xFFFFC04D, 0xFFFF3D1F)
						.add(feet.x + random.nextGaussian() * 0.10, floor + 0.16, feet.z + random.nextGaussian() * 0.10, 0, 0.012, 0);
			}
		} else if (type.index() >= LIGHTS.length) {
			Sparkle sparkle = Sparkle.values()[type.index() - LIGHTS.length];
			for (int i = 0; i < amount.asInt(); i++) {
				sparkle.kind(tint, 0.62F * size).life(length.asInt()).gravity(sparkle == Sparkle.BUBBLES || sparkle == Sparkle.SOULS ? -0.002F : 0.0006F).drag(0.90F)
						.light(Math.max(0.6F, Body.light(client, feet)))
						.add(feet.x + random.nextGaussian() * 0.14, feet.y + 0.15 + random.nextDouble() * 1.1, feet.z + random.nextGaussian() * 0.14, random.nextGaussian() * 0.012, random.nextDouble() * 0.015,
								random.nextGaussian() * 0.012);
			}
		}
	}

	private int colorAt(float share) {
		return type.index() == 2 ? Colors.fromHsv(share * 0.9F - AnimationManager.time() * 0.4F, 0.75F, 1, 1) : color.followsTheme().on() ? ThemeManager.accentWave(share * 4) : color.own().argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (type.index() == 5) {
			drawSteps(canvas, client, partialTick);
			return;
		}
		if (points.size() < 2 || type.index() >= 5) {
			return;
		}
		// The newest point follows the player smoothly, the oldest one disappears smoothly.
		Vec3 now = client.player.getPosition(partialTick);
		int last = points.size() - 1;
		boolean band = type.index() == 0 || type.index() == 2;
		float height = band ? thickness.asFloat() * 0.11F : 0;
		Vec3 previous = points.getFirst().lerp(points.get(1), partialTick);
		float time = AnimationManager.time();
		Random random = new Random((long) (time * 24));
		Vec3[] before = new Vec3[2];
		for (int i = 1; i <= last; i++) {
			Vec3 point = i == last && wanted(client) ? now : points.get(i);
			float from = (i - 1F) / last;
			float to = (float) i / last;
			int fromColor = Colors.fade(colorAt(from), from * from);
			int toColor = Colors.fade(colorAt(to), to * to);
			if (type.index() == 3) {
				// Two threads around the way
				for (int thread = 0; thread < 2; thread++) {
					float angle = i * 0.55F - time * 3 + thread * Mth.PI;
					Vec3 way = point.subtract(previous);
					Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
					float wide = thickness.asFloat() * 0.085F * (0.4F + 0.6F * to);
					Vec3 at = point.add(side.x * Mth.cos(angle) * wide, 0.9 + Mth.sin(angle) * wide, side.z * Mth.cos(angle) * wide);
					if (before[thread] != null) {
						int tint = thread == 0 ? toColor : Colors.fade(Colors.mix(colorAt(to + 0.3F), 0xFFFFFFFF, 0.35F), to * to);
						canvas.ribbon(before[thread], at, 0.035F, 0.035F, tint, tint, 1);
					}
					before[thread] = at;
				}
			} else if (point.distanceToSqr(previous) > 1.0E-5) {
				if (band) {
					// An upright veil of light with a bright upper and lower edge
					canvas.veil(previous.add(0, 0.08, 0), point.add(0, 0.08, 0), height, Colors.fade(fromColor, 0.45F), Colors.fade(toColor, 0.45F));
					canvas.ribbon(previous.add(0, 0.08, 0), point.add(0, 0.08, 0), 0.045F, 0.045F, fromColor, toColor, 1);
					canvas.ribbon(previous.add(0, 0.08 + height, 0), point.add(0, 0.08 + height, 0), 0.045F, 0.045F, fromColor, toColor, 1);
				} else if (type.index() == 4) {
					Vec3 jump = point.add(random.nextGaussian() * 0.07, 0.9 + random.nextGaussian() * 0.13, random.nextGaussian() * 0.07);
					if (before[0] != null) {
						float width = thickness.asFloat() * 0.012F;
						canvas.ribbon(before[0], jump, width * 3.5F * from, width * 3.5F * to, Colors.fade(fromColor, 0.4F), Colors.fade(toColor, 0.4F), 1);
						canvas.ribbon(before[0], jump, width * from, width * to, Colors.mix(fromColor, 0xFFFFFFFF, 0.6F), Colors.mix(toColor, 0xFFFFFFFF, 0.6F), 1);
					}
					before[0] = jump;
				} else {
					float width = thickness.asFloat() * 0.035F;
					canvas.ribbon(previous.add(0, 0.9, 0), point.add(0, 0.9, 0), width * from, width * to, fromColor, toColor, 1);
				}
			}
			previous = point;
		}
	}

	private void drawSteps(WorldCanvas canvas, Minecraft client, float partialTick) {
		float size = 0.13F + thickness.asFloat() * 0.012F;
		for (Step step : steps) {
			float age = (client.level.getGameTime() - step.time + partialTick) / (length.asFloat() * 3);
			float fade = Mth.clamp((1 - age) * 1.6F, 0, 1);
			int tint = Colors.fade(color.followsTheme().on() ? ThemeManager.accentWave(step.time * 0.12F) : color.own().argb(), fade);
			double c = -Math.sin(step.yaw);
			double d = Math.cos(step.yaw);
			// Sole and heel, and a ring that runs away from every new step
			canvas.ground(Shape.DISC, step.place.x + c * 0.07, step.place.y, step.place.z + d * 0.07, size * 0.62F, 0, tint, 1, 0.35F, 0, 0);
			canvas.ground(Shape.DISC, step.place.x - c * 0.12, step.place.y, step.place.z - d * 0.12, size * 0.44F, 0, tint, 1, 0.35F, 0, 0);
			canvas.ground(Shape.GLOW, step.place.x, step.place.y, step.place.z, size * 2.4F, 0, Colors.fade(tint, 0.5F), 1, 0, 0, 0);
			float ring = Math.min(1, age * 6);
			if (ring < 1) {
				canvas.ground(Shape.RING, step.place.x, step.place.y + 0.005, step.place.z, size * 4, 0, Colors.fade(tint, 1 - ring), 1, 0.15F + 0.8F * ring, 0.05F, 0);
			}
		}
	}
}

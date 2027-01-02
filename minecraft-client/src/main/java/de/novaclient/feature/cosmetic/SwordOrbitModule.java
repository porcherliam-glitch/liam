package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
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
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Swords of light that float around you and dash at whoever you hit. */
public final class SwordOrbitModule extends Module implements WorldEffect {
	private record Falling(Vec3 place, float start, float lean, float yaw) {
	}

	private static final float FLIGHT = 0.62F;

	private final ModeSetting form = mode("form", "Anordnung", "Fächer hinter dem Rücken", "Kreisen um dich", "Krone über dem Kopf", "Schwebende Reihe", "Flügel aus Schwertern", "Schild vor dir", "Rad hinter dir");
	private final ModeSetting sword;
	private final NumberSetting amount = number("amount", "Anzahl", 6, 1, 12, 1);
	private final NumberSetting size = number("size", "Größe (%)", 75, 30, 160, 5);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 0, 400, 10);
	private final NumberSetting radius = number("radius", "Abstand (%)", 100, 50, 250, 10);
	private final BoolSetting attack = bool("attack", "Fliegen beim Treffer auf den Gegner", true);
	private final BoolSetting all = bool("all", "Alle auf einmal (sonst der Reihe nach)", false);
	private final BoolSetting rain = bool("rain", "Schwertregen bei kritischen Treffern", true);
	private final BoolSetting glowing = bool("glowing", "Aus Licht statt aus Metall", true);
	private final BoolSetting floor = bool("floor", "Lichtkreis unter dir", false);
	private final ThemedColor color = themedColor();
	private final float[] starts = new float[12];
	private final Vec3[] goals = new Vec3[12];
	private final Matrix4f place = new Matrix4f();
	private final Matrix4f goal = new Matrix4f();
	private final Vector3f from = new Vector3f();
	private final Vector3f to = new Vector3f();
	private final Quaternionf fromTurn = new Quaternionf();
	private final Quaternionf toTurn = new Quaternionf();
	private final List<Falling> falling = new ArrayList<>();
	private float turn;
	private int next;

	public SwordOrbitModule() {
		super("sword_orbit", "Sword Orbit", Category.COSMETICS, "Schwebende 3D-Schwerter um dich herum, als Fächer, Flügel oder Rad. Beim Treffer schießen sie los, bei kritischen regnet es Schwerter.");
		sword = mode("sword", "Schwert", SwordsModule.names());
		Arrays.fill(starts, -100);
	}

	public void onHit(LivingEntity target, boolean critical) {
		if (!isEnabled()) {
			return;
		}
		float now = AnimationManager.time();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		if (critical && rain.on() && falling.size() < 30) {
			double ground = Particles.ground(target.getX(), target.getY() + 0.5, target.getZ());
			for (int i = 0; i < 7; i++) {
				double angle = i * Math.PI * 2 / 7 + random.nextDouble() * 0.5;
				double far = i == 0 ? 0 : 0.5 + random.nextDouble() * 0.9;
				falling.add(new Falling(new Vec3(target.getX() + Math.cos(angle) * far, ground, target.getZ() + Math.sin(angle) * far), now + i * 0.035F, (random.nextFloat() - 0.5F) * 0.5F, random.nextFloat() * 6));
			}
		}
		if (!attack.on()) {
			return;
		}
		for (int i = 0; i < (all.on() ? amount.asInt() : 1); i++) {
			int index = next++ % amount.asInt();
			if (now - starts[index] > FLIGHT) {
				starts[index] = now + (all.on() ? i * 0.03F : 0);
				goals[index] = target.getBoundingBox().getCenter().add((random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * target.getBbHeight() * 0.5, (random.nextDouble() - 0.5) * 0.3);
			}
		}
	}

	/** Where a sword rests, as a matrix for a model that stands upright on its grip. */
	private void rest(WorldCanvas canvas, LocalPlayer player, float partialTick, int i, int count) {
		float scale = 0.72F * size.asFloat() / 100;
		float far = radius.asFloat() / 100;
		float wave = Mth.sin(turn * 1.7F + i * 0.9F) * 0.035F;
		float share = count == 1 ? 0 : i / (count - 1F) * 2 - 1;
		switch (form.index()) {
			case 1 -> {
				Vec3 feet = player.getPosition(partialTick);
				float angle = turn * 0.9F + i * Mth.TWO_PI / count;
				place.set(canvas.model(feet.x, feet.y + 0.25 + wave * 2, feet.z)).rotateY(-angle).translate(1.05F * far, 0, 0).rotateZ(-0.16F).rotateY(turn * 1.3F);
			}
			case 2 -> {
				Vec3 feet = player.getPosition(partialTick);
				float angle = turn * 0.6F + i * Mth.TWO_PI / count;
				place.set(canvas.model(feet.x, feet.y + player.getBbHeight() + 0.42 + wave, feet.z)).rotateY(-angle).translate(0.30F * far, 0, 0).rotateZ(-1.05F);
				scale *= 0.62F;
			}
			case 4 -> {
				// Two fans, left and right, the longest swords on top
				boolean left = i % 2 == 0;
				int pair = i / 2;
				int pairs = Math.max(1, (count + 1) / 2);
				float spread = pairs == 1 ? 0.5F : pair / (pairs - 1F);
				float beat = 0.10F * Mth.sin(turn * 2);
				place.set(Body.torso(canvas, player, partialTick)).translate(left ? 0.10F : -0.10F, 1.12F, -0.24F).rotateY(left ? -0.25F - beat : 0.25F + beat)
						.rotateZ((left ? -1 : 1) * (0.55F + 1.25F * spread + beat)).translate(0, 0.16F * far, 0);
				scale *= 1.15F - 0.45F * spread;
			}
			case 5 -> {
				float angle = (share * 0.62F + 0.06F * Mth.sin(turn)) * Mth.HALF_PI;
				place.set(Body.torso(canvas, player, partialTick)).rotateY(angle).translate(0, 0.35F + wave, 1.05F * far).rotateY(turn * 0.4F + i);
			}
			case 6 -> {
				float angle = turn * 0.8F + i * Mth.TWO_PI / count;
				place.set(Body.torso(canvas, player, partialTick)).translate(0, 1.25F, -0.45F).rotateZ(angle).translate(0, 0.42F * far, 0);
			}
			case 3 -> place.set(Body.torso(canvas, player, partialTick)).translate(share * 0.85F * far, 0.95F + wave - 0.16F * share * share, -0.62F).rotateZ(Mth.PI).translate(0, -0.9F, 0);
			default -> place.set(Body.torso(canvas, player, partialTick)).translate(0, 1.02F, -0.42F - 0.02F * i).rotateZ(-share * 1.35F).translate(0, (0.34F + wave) * far, 0);
		}
		place.scale(scale);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		turn += AnimationManager.delta() * speed.asFloat() / 100;
		LocalPlayer player = client.player;
		boolean seen = Body.isVisible(client);
		float now = AnimationManager.time();
		int count = amount.asInt();
		Model3d model = SwordsModule.model(sword.index());
		float light = glowing.on() ? 1 : Body.light(client, player.getEyePosition(partialTick));
		drawRain(canvas, model, now);
		if (floor.on() && seen) {
			Vec3 feet = player.getPosition(partialTick);
			canvas.ground(Shape.RUNE, feet.x, feet.y + 0.04, feet.z, 1.25F * radius.asFloat() / 100, 0, Colors.fade(color.argb(), 0.75F), 1, 0, 0, turn * 0.6F);
		}
		for (int i = 0; i < count; i++) {
			float t = (now - starts[i]) / FLIGHT;
			boolean flies = t >= 0 && t < 1 && goals[i] != null;
			if (!seen && !flies) {
				continue;
			}
			rest(canvas, player, partialTick, i, count);
			if (flies) {
				fly(canvas, i, t);
			}
			canvas.draw(model, place, color.argb(), now + i, light, glowing.on());
		}
		canvas.endModel();
	}

	/** There and back: pointing at the opponent on the way, through the body, and home again. */
	private void fly(WorldCanvas canvas, int i, float t) {
		float share = t < 0.45F ? ease(t / 0.45F) : 1 - ease((t - 0.45F) / 0.55F);
		place.getTranslation(from);
		fromTurn.setFromUnnormalized(place);
		Vector3f aim = canvas.relative(goals[i]);
		to.set(aim).sub(from);
		if (to.lengthSquared() < 0.01F) {
			return;
		}
		toTurn.rotationTo(new Vector3f(0, 1, 0), new Vector3f(to).normalize());
		float length = 1.1F * size.asFloat() / 100;
		// The tip arrives at the opponent, not the grip.
		Vector3f end = new Vector3f(aim).sub(new Vector3f(to).normalize().mul(length * 0.55F));
		float scale = place.getScale(new Vector3f()).y;
		Vector3f now = new Vector3f(from).lerp(end, share);
		Quaternionf turned = new Quaternionf(fromTurn).slerp(toTurn, Mth.clamp(share * 2.2F, 0, 1));
		place.identity().translate(now).rotate(turned).scale(scale);
		if (t < 0.6F) {
			Vec3 camera = canvas.camera();
			Vec3 tail = camera.add(from.x, from.y, from.z);
			Vec3 head = camera.add(now.x, now.y, now.z);
			float fade = 1 - t / 0.6F;
			canvas.ribbon(tail, head, 0.01F, 0.09F, Colors.fade(color.argb(), 0), Colors.fade(color.argb(), fade), 1);
		}
	}

	private static float ease(float t) {
		float k = Mth.clamp(t, 0, 1);
		return k * k * (3 - 2 * k);
	}

	/** Swords that come down point first, stay in the ground for a moment and dissolve. */
	private void drawRain(WorldCanvas canvas, Model3d model, float now) {
		falling.removeIf(sword -> now - sword.start > 1.35F);
		for (Falling sword : falling) {
			float age = now - sword.start;
			if (age < 0) {
				continue;
			}
			float down = Math.min(1, age / 0.17F);
			float gone = Mth.clamp((age - 0.95F) / 0.40F, 0, 1);
			float length = 0.95F * size.asFloat() / 75;
			double y = sword.place.y + 5.5 * (1 - down * down) + length * 1.12F;
			place.identity();
			canvas.place(place, sword.place.x, y, sword.place.z).rotateY(sword.yaw).rotateZ(Mth.PI + sword.lean).scale(length * (1 - gone * 0.4F));
			if (gone < 1) {
				canvas.draw(model, place, Colors.fade(color.argb(), 1 - gone), now, 1, true);
			}
			Vec3 foot = sword.place.add(0, 0.05, 0);
			if (down < 1) {
				canvas.ribbon(foot.add(0, y - foot.y + 3, 0), foot.add(0, y - foot.y, 0), 0.01F, 0.10F, 0, color.argb(), 1);
			} else {
				float wave = Math.min(1, (age - 0.17F) / 0.35F);
				canvas.ground(Shape.SHOCKWAVE, foot.x, foot.y, foot.z, 0.9F, 0, Colors.fade(color.argb(), 1 - wave), 1, 0.1F + 0.85F * wave, 0, sword.yaw);
				canvas.ground(Shape.CRACKS, foot.x, foot.y - 0.01, foot.z, 0.55F, sword.yaw, Colors.fade(color.argb(), 0.8F * (1 - gone)), 0.8F, 1, 0, sword.yaw);
			}
		}
	}
}

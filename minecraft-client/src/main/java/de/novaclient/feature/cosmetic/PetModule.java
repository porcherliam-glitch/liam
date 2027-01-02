package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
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
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A small friend that floats, walks or rides with you and shows what it feels. */
public final class PetModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Begleiter", "Geist", "Flamme", "Planet", "Kristall", "Münze", "Drache", "Katze", "Pinguin", "Axolotl", "Ente", "Biene", "UFO");
	private final ModeSetting way = mode("way", "Wie er dir folgt", "Schwebt neben dir", "Kreist um dich", "Sitzt auf der Schulter", "Läuft hinter dir her");
	private final ModeSetting side = mode("side", "Seite", "Rechts", "Links");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 300, 10);
	private final TextSetting label = text("label", "Name deines Begleiters", "", "zum Beispiel Funki");
	private final BoolSetting feelings = bool("feelings", "Zeigt Gefühle (freut sich, schläft)", true);
	private final BoolSetting sparkle = bool("sparkle", "Funken", true);
	private final BoolSetting firstPerson = bool("first_person", "Auch in der Ich-Ansicht sichtbar", true);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();
	private final Matrix4f part = new Matrix4f();
	private Vec3 position;
	private Vec3 before;
	private float yaw;
	private float yawBefore;
	private int still;
	private int joy;
	private float walked;
	private float walkedBefore;

	public PetModule() {
		super("pet", "Pets", Category.COSMETICS, "Zwölf Begleiter in 3D: Drache, Katze, Pinguin, Axolotl, Ente, Biene, UFO und mehr. Sie freuen sich über Treffer und schlafen ein (Crypto Pets).");
		side.showIf(() -> way.index() == 0 || way.index() == 2);
	}

	@Override
	protected void onDisable(Minecraft client) {
		position = null;
	}

	/** It jumps for joy. @param kill even more than after a hit */
	public void onHit(boolean kill) {
		joy = Math.max(joy, kill ? 50 : 12);
	}

	private boolean sleeps() {
		return feelings.on() && still > 300;
	}

	private Vec3 goal(LocalPlayer player) {
		float body = (float) Math.toRadians(player.yBodyRot);
		double right = side.is("Rechts") ? 1 : -1;
		double ahead = -Mth.sin(body);
		double along = Mth.cos(body);
		return switch (way.index()) {
			case 1 -> {
				float angle = AnimationManager.time() * 1.1F;
				yield player.position().add(Mth.cos(angle) * 1.25, player.getBbHeight() * 0.72 + 0.18 * Mth.sin(angle * 1.7F), Mth.sin(angle) * 1.25);
			}
			case 2 -> player.position().add(-Mth.cos(body) * 0.36 * right, player.getBbHeight() * 0.80 + 0.19 * size.get() / 100, -Mth.sin(body) * 0.36 * right);
			case 3 -> {
				Vec3 behind = player.position().add(-ahead * 1.5 - Mth.cos(body) * 0.5, 0, -along * 1.5 - Mth.sin(body) * 0.5);
				yield new Vec3(behind.x, Particles.ground(behind.x, player.getY() + 1.2, behind.z) + 0.21 * size.get() / 100, behind.z);
			}
			// Slightly in front, so that you can see it yourself
			default -> player.position().add(-Mth.cos(body) * 0.85 * right + ahead * 0.35, player.getBbHeight() * 0.95, -Mth.sin(body) * 0.85 * right + along * 0.35);
		};
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		Vec3 target = goal(player);
		joy = Math.max(0, joy - 1);
		still = player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4 && joy == 0 ? still + 1 : 0;
		if (position == null || position.distanceToSqr(target) > 144) {
			position = before = target;
			yaw = yawBefore = -player.yBodyRot;
			return;
		}
		before = position;
		position = way.index() == 3 && position.distanceTo(target) < 0.5 ? new Vec3(position.x, Mth.lerp(0.4, position.y, target.y), position.z) : position.lerp(target, way.index() == 2 ? 0.75 : way.index() == 3 ? 0.14 : 0.20);
		Vec3 step = position.subtract(before);
		walkedBefore = walked;
		walked += (float) Math.min(0.5, step.horizontalDistance()) * 5;
		yawBefore = yaw;
		float wanted = way.index() == 2 ? -player.yBodyRot : (way.index() == 1 || way.index() == 3) && step.horizontalDistanceSqr() > 4.0E-4 ? (float) Math.toDegrees(Math.atan2(step.x, step.z)) : way.index() == 0 ? -player.getYRot() : yaw;
		yaw += Mth.wrapDegrees(wanted - yaw) * (way.index() == 2 ? 0.6F : 0.18F);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		int tint = color.argb();
		if (sparkle.on() && !sleeps() && random.nextInt(3) == 0) {
			new Particles.Kind(Shape.SPARK).size(0.055F * size.asFloat() / 100, 0.5F).life(26).gravity(0.0015F).drag(0.95F).twinkle(0.5F).color(Colors.mix(tint, 0xFFFFFFFF, 0.5F), tint)
					.burst(position.x, position.y, position.z, 1, 0.03);
		}
		if (feelings.on() && joy > 20 && random.nextInt(3) == 0) {
			Sparkle.HEARTS.kind(tint, 0.6F).add(position.x + random.nextGaussian() * 0.12, position.y + 0.25, position.z + random.nextGaussian() * 0.12, 0, 0.03, 0);
		}
		if (type.is("UFO") && sparkle.on() && random.nextInt(4) == 0) {
			new Particles.Kind(Shape.GLOW).size(0.05F, 0.4F).life(18).gravity(-0.002F).color(tint, tint).add(position.x + random.nextGaussian() * 0.10, position.y - 0.5, position.z + random.nextGaussian() * 0.10, 0, 0.02, 0);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (position == null || client.player.isInvisible() || !firstPerson.on() && !client.gameRenderer.getMainCamera().isDetached()) {
			return;
		}
		float time = AnimationManager.time();
		Vec3 at = before.lerp(position, partialTick);
		boolean walks = way.index() == 3;
		boolean asleep = sleeps();
		float happy = feelings.on() ? Math.max(0, joy - partialTick) : 0;
		float jump = happy > 0 ? Math.abs(Mth.sin(happy * 0.42F)) * Math.min(0.32F, happy * 0.03F) : 0;
		float steps = Mth.lerp(partialTick, walkedBefore, walked);
		float bob = walks ? Math.abs(Mth.sin(steps * 2.4F)) * 0.07F : way.index() == 2 ? 0 : 0.055F * Mth.sin(time * (asleep ? 0.9F : 2.1F));
		double x = at.x;
		double y = at.y + bob + jump;
		double z = at.z;
		float scale = 0.21F * size.asFloat() / 100;
		int tint = color.argb();
		float light = Body.light(client, at);
		float turn = (float) Math.toRadians(Mth.rotLerp(partialTick, yawBefore, yaw)) + (happy > 24 ? (50 - happy) * 0.5F : 0);
		// Leans into the movement
		float speed = (float) Math.min(0.5, position.distanceTo(before) * 1.4);
		canvas.place(place, x, y, z).rotateY(turn);
		if (asleep) {
			place.rotateZ(0.16F).scale(1, 0.94F + 0.05F * Mth.sin(time * 1.6F), 1);
			for (int i = 0; i < 3; i++) {
				float rise = (time * 0.32F + i / 3F) % 1;
				canvas.text(UiFont.SEMIBOLD, "z", x + 0.10 + rise * 0.16, y + scale * 1.1 + rise * 0.42, z, 0.07F + 0.08F * rise, 0, 0, Colors.fade(0xFFFFFFFF, Mth.sin(rise * Mth.PI) * 0.9F), true);
			}
		}
		if (!label.get().isBlank()) {
			canvas.text(UiFont.SEMIBOLD, label.get(), x, y + scale * 1.75, z, 0.10F, 0, 0, Colors.mix(tint, 0xFFFFFFFF, 0.55F), true);
		}
		if (walks || way.index() == 2) {
			canvas.ground(Shape.DISC, x, at.y - scale * 0.98, z, scale * 0.9F, 0, 0x50000000, 0, 0.8F, 0, 0);
		}
		draw(canvas, x, y, z, scale, tint, light, time, speed, walks ? steps : time * 1.2F, asleep);
	}

	private void draw(WorldCanvas canvas, double x, double y, double z, float scale, int tint, float light, float time, float speed, float steps, boolean asleep) {
		float soft = Math.max(0.55F, light);
		float waddle = asleep ? 0 : Mth.sin(steps * 2.4F);
		switch (type.get()) {
			case "Geist" -> {
				canvas.draw(Model3d.GHOST, place.rotateX(speed).rotateZ(0.10F * Mth.sin(time * 1.3F)).scale(scale), tint, time, soft, false);
				canvas.glow(x, y, z, scale * 2.4F, Colors.fade(tint, 0.20F));
			}
			case "Flamme" -> {
				canvas.draw(Model3d.FLAME, place.rotateX(-speed * 0.8F).scale(scale), tint, time, 1, false);
				canvas.glow(x, y, z, scale * 3.2F, Colors.fade(tint, 0.38F));
			}
			case "Planet" -> {
				place.rotateZ(0.38F).rotateX(0.20F).scale(scale * 1.15F);
				canvas.draw(Model3d.PLANET, place, tint, time, Math.max(0.6F, light), false);
				canvas.draw(Model3d.PLANET_RING, place, tint, time, Math.max(0.6F, light), false);
				canvas.glow(x, y, z, scale * 2.2F, Colors.fade(tint, 0.22F));
			}
			case "Münze" -> {
				canvas.draw(Model3d.COIN, place.rotateZ(0.10F * Mth.sin(time)).rotateY(time * 2.4F).rotateX(Mth.HALF_PI).scale(scale * 1.1F), tint, time, Math.max(0.7F, light), false);
				canvas.glow(x, y, z, scale * 2.2F, Colors.fade(0xFFFFC04D, 0.20F));
			}
			case "Drache" -> {
				place.rotateX(speed * 0.5F).rotateZ(0.06F * waddle).scale(scale * 1.15F);
				float beat = asleep ? 0.2F : Mth.sin(time * (9 + speed * 14));
				for (int wing = -1; wing <= 1; wing += 2) {
					part.set(place).translate(wing * 0.16F, 0.02F, -0.26F).rotateY(Mth.PI).rotateY(wing * (0.35F + 0.55F * beat)).rotateZ(-wing * 0.15F).scale(0.58F);
					canvas.draw(wing < 0 ? Model3d.DRAGON_WING : Model3d.DRAGON_WING_RIGHT, part, tint, time, soft, false);
				}
				canvas.draw(Model3d.MINI_DRAGON, place, tint, time, soft, false);
			}
			case "Biene" -> {
				place.rotateX(speed * 0.8F).rotateZ(0.08F * Mth.sin(time * 2.3F)).scale(scale * 1.05F);
				for (int wing = -1; wing <= 1; wing += 2) {
					for (int pair = 0; pair < 2; pair++) {
						part.set(place).translate(wing * 0.20F, 0.44F, 0.06F - pair * 0.26F).rotateY(wing < 0 ? Mth.PI : 0).rotateY(wing * (0.25F + pair * 0.45F))
								.rotateZ(0.30F + (asleep ? 0.1F : 0.55F * Mth.sin(time * 70 + pair))).scale(1 - pair * 0.25F);
						canvas.draw(Model3d.BEE_WING, part, tint, time, 1, false);
					}
				}
				canvas.draw(Model3d.BEE, place, tint, time, soft, false);
			}
			case "UFO" -> {
				canvas.draw(Model3d.UFO, place.rotateX(speed * 0.9F).rotateY(time * 0.9F).scale(scale * 1.25F), tint, time, soft, false);
				canvas.beam(x, y - scale * 2.6, z, scale * 0.55F, scale * 2.3F, Colors.fade(tint, 0.55F), time * 1.4F);
			}
			case "Axolotl" -> canvas.draw(Model3d.AXOLOTL, place.rotateX(-speed * 0.4F + 0.05F * Mth.sin(time * 1.7F)).rotateY(0.14F * waddle).rotateZ(0.07F * Mth.sin(time * 2.1F)).scale(scale * 1.15F), tint, time, soft, false);
			case "Katze", "Pinguin", "Ente" -> canvas.draw(type.is("Katze") ? Model3d.CAT : type.is("Ente") ? Model3d.DUCK : Model3d.PENGUIN, place.rotateZ(0.12F * waddle).rotateY(0.10F * Mth.sin(time * 0.9F)).scale(scale * 1.12F), tint, time, soft, false);
			default -> {
				canvas.draw(Model3d.CRYSTAL, place.rotateZ(0.16F).rotateY(time * 0.9F).scale(scale * 1.15F), tint, time, 1, false);
				canvas.glow(x, y, z, scale * 2.6F, Colors.fade(tint, 0.30F));
				// Small splinters circle around it
				for (int i = 0; i < 4; i++) {
					float angle = time * 1.3F + i * Mth.HALF_PI;
					canvas.place(place, x + Mth.cos(angle) * scale * 1.5, y + Mth.sin(time * 1.7F + i * 2) * scale * 0.45, z + Mth.sin(angle) * scale * 1.5)
							.rotateXYZ(0.4F, time * 2 + i, 0.5F).scale(scale * 0.24F);
					canvas.draw(Model3d.CRYSTAL, place, Colors.mix(tint, 0xFFFFFFFF, 0.25F), time + i, 1, false);
				}
			}
		}
	}
}

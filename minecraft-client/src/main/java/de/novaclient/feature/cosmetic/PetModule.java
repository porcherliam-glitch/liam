package de.novaclient.feature.cosmetic;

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
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A small friend that floats next to you and follows with a little delay. */
public final class PetModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Begleiter", "Geist", "Flamme", "Planet", "Kristall", "Münze");
	private final ModeSetting side = mode("side", "Seite", "Rechts", "Links");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 10);
	private final BoolSetting sparkle = bool("sparkle", "Funken", true);
	private final BoolSetting firstPerson = bool("first_person", "Auch in der Ich-Ansicht sichtbar", true);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();
	private Vec3 position;
	private Vec3 before;
	private float yaw;
	private float yawBefore;

	public PetModule() {
		super("pet", "Pets", Category.COSMETICS, "Geist, Flamme, Planet, Kristall oder Krypto-Münze folgt dir (Crypto Pets).");
	}

	@Override
	protected void onDisable(Minecraft client) {
		position = null;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		float body = (float) Math.toRadians(player.yBodyRot);
		double right = side.is("Rechts") ? 1 : -1;
		// Slightly in front, so that you can see it yourself
		Vec3 target = player.position().add(-Mth.cos(body) * 0.85 * right - Mth.sin(body) * 0.35, player.getBbHeight() * 0.95,
				-Mth.sin(body) * 0.85 * right + Mth.cos(body) * 0.35);
		if (position == null || position.distanceToSqr(target) > 144) {
			position = before = target;
			yaw = yawBefore = -player.yBodyRot;
			return;
		}
		before = position;
		position = position.lerp(target, 0.20);
		yawBefore = yaw;
		yaw += Mth.wrapDegrees(-player.getYRot() - yaw) * 0.18F;
		if (sparkle.on() && ThreadLocalRandom.current().nextInt(3) == 0) {
			int tint = color.argb();
			new Particles.Kind(Shape.SPARK).size(0.055F * size.asFloat() / 100, 0.5F).life(26).gravity(0.0015F).drag(0.95F).color(Colors.mix(tint, 0xFFFFFFFF, 0.5F), tint)
					.burst(position.x, position.y, position.z, 1, 0.03);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (position == null || client.player.isInvisible() || !firstPerson.on() && !client.gameRenderer.getMainCamera().isDetached()) {
			return;
		}
		float time = AnimationManager.time();
		Vec3 at = before.lerp(position, partialTick);
		double x = at.x;
		double y = at.y + 0.055 * Mth.sin(time * 2.1F);
		double z = at.z;
		float scale = 0.21F * size.asFloat() / 100;
		int tint = color.argb();
		float light = Body.light(client, at);
		float turn = (float) Math.toRadians(Mth.rotLerp(partialTick, yawBefore, yaw));
		// Leans into the movement
		float speed = (float) Math.min(0.5, position.distanceTo(before) * 1.4);
		canvas.place(place, x, y, z).rotateY(turn);
		switch (type.index()) {
			case 0 -> {
				canvas.draw(Model3d.GHOST, place.rotateX(speed).rotateZ(0.10F * Mth.sin(time * 1.3F)).scale(scale), tint, time, Math.max(0.55F, light), false);
				canvas.glow(x, y, z, scale * 2.4F, Colors.fade(tint, 0.20F));
			}
			case 1 -> {
				canvas.draw(Model3d.FLAME, place.rotateX(-speed * 0.8F).scale(scale), tint, time, 1, false);
				canvas.glow(x, y, z, scale * 3.2F, Colors.fade(tint, 0.38F));
			}
			case 2 -> {
				place.rotateZ(0.38F).rotateX(0.20F).scale(scale * 1.15F);
				canvas.draw(Model3d.PLANET, place, tint, time, Math.max(0.6F, light), false);
				canvas.draw(Model3d.PLANET_RING, place, tint, time, Math.max(0.6F, light), false);
				canvas.glow(x, y, z, scale * 2.2F, Colors.fade(tint, 0.22F));
			}
			case 4 -> {
				canvas.draw(Model3d.COIN, place.rotateZ(0.10F * Mth.sin(time)).rotateY(time * 2.4F).rotateX(Mth.HALF_PI).scale(scale * 1.1F), tint, time, Math.max(0.7F, light), false);
				canvas.glow(x, y, z, scale * 2.2F, Colors.fade(0xFFFFC04D, 0.20F));
			}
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

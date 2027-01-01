package de.novaclient.feature.world;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Snow, petals or fireflies around you. Every particle follows a fixed path through a box that repeats
 * endlessly, so nothing has to be stored or updated.
 */
public final class WorldParticlesModule extends Module implements WorldEffect {
	private final ModeSetting type = mode("type", "Art", "Schnee", "Glühwürmchen", "Blütenblätter", "Sterne", "Herzen", "Blasen", "Glut");
	private final NumberSetting amount = number("amount", "Menge", 350, 50, 1200, 50);
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final NumberSetting range = number("range", "Umkreis (Blöcke)", 18, 8, 40, 2);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 10, 300, 10);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();
	private float time;

	public WorldParticlesModule() {
		super("world_particles", "Ambient Particles", Category.WORLD, "Schnee, Blüten, Glühwürmchen oder Sterne in der Luft.");
	}

	private static float random(int index, int salt) {
		int value = index * 374761393 + salt * 668265263;
		value = (value ^ value >>> 13) * 1274126177;
		return ((value ^ value >>> 16) & 0xFFFFFF) / (float) 0x1000000;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!client.isPaused()) {
			time += AnimationManager.delta() * speed.asFloat() / 100;
		}
		Model3d model = switch (type.index()) {
			case 0 -> Model3d.SNOWFLAKE_SMALL;
			case 2 -> Model3d.PETAL_SMALL;
			case 4 -> Model3d.HEART_SMALL;
			case 5 -> Model3d.BUBBLE_SMALL;
			default -> null;
		};
		Shape shape = type.is("Sterne") ? Shape.SPARK : Shape.GLOW;
		// Blocks per second downwards and sideways.
		float fall = switch (type.index()) {
			case 0 -> 1.1F;
			case 2 -> 0.9F;
			case 4, 5 -> -0.35F;
			case 6 -> -0.8F;
			default -> 0;
		};
		float drift = type.is("Glühwürmchen") || type.is("Sterne") ? 0.9F : 0.45F;
		float baseSize = switch (type.index()) {
			case 1 -> 0.13F;
			case 3 -> 0.20F;
			case 2 -> 0.11F;
			case 4 -> 0.09F;
			case 5 -> 0.12F;
			case 6 -> 0.05F;
			default -> 0.08F;
		} * size.asFloat() / 100;
		boolean underSky = type.is("Schnee") || type.is("Blütenblätter");
		int tint = color.argb();
		int main = switch (type.index()) {
			case 0 -> Colors.mix(tint, 0xFFD8EEFF, 0.80F);
			case 2 -> Colors.mix(tint, 0xFFFF8FBE, 0.70F);
			case 4 -> Colors.mix(tint, 0xFFFF4D78, 0.70F);
			default -> tint;
		};
		Vec3 camera = canvas.camera();
		float light = Math.max(0.45F, Body.light(client, camera));
		float box = range.asFloat() * 2;
		float height = box * 0.7F;
		int total = amount.asInt();
		for (int i = 0; i < total; i++) {
			float own = random(i, 7);
			double wobble = time * (0.5 + own) + i;
			double x = wrap(random(i, 1) * box + Math.sin(wobble) * drift + time * 0.25, camera.x, box);
			double y = wrap(random(i, 2) * height - time * fall * (0.7 + 0.6 * own) + Math.sin(wobble * 0.7) * drift * 0.4, camera.y, height);
			double z = wrap(random(i, 3) * box + Math.cos(wobble * 0.9) * drift, camera.z, box);
			if (underSky && y < client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z))) {
				continue;
			}
			// Fade out towards the edge of the box, so that nobody sees particles jump to the other side.
			float edge = (float) Math.max(Math.max(Math.abs(x - camera.x), Math.abs(z - camera.z)) / (box / 2), Math.abs(y - camera.y) / (height / 2));
			float alpha = Mth.clamp((1 - edge) * 4, 0, 1) * Mth.clamp((float) (canvas.distance(x, y, z) - 0.6), 0, 1);
			if (type.index() == 1 || type.index() == 3) {
				alpha *= 0.25F + 0.75F * Mth.square(0.5F + 0.5F * Mth.sin(time * (1.5F + 2 * own) + i * 2.4F));
			}
			if (alpha <= 0.01F) {
				continue;
			}
			float scale = baseSize * (0.6F + 0.8F * random(i, 5));
			if (model != null) {
				// Every particle turns around its own axis while it falls.
				float turn = time * (0.6F + own) * (i % 2 == 0 ? 1 : -1);
				canvas.place(place, x, y, z);
				if (type.is("Herzen")) {
					canvas.faceCamera(place, x, z).rotateY(0.6F * Mth.sin(turn * 2 + i));
				} else if (!type.is("Blasen")) {
					place.rotateXYZ(i + turn * 1.4F, i * 2.3F + turn, i * 1.7F + turn * 0.6F);
				}
				canvas.draw(model, place.scale(scale * alpha), main, time + own * 9, light, false);
			} else {
				canvas.billboard(shape, x, y, z, scale, 0, Colors.fade(i % 3 == 0 ? Colors.mix(main, 0xFFFFFFFF, 0.4F) : main, alpha), 1, 0.6F, 0, own * 6);
			}
		}
	}

	/** Repeats a position so that it is always less than half a box away from the camera. */
	private static double wrap(double position, double camera, float box) {
		return camera + Mth.positiveModulo(position - camera + box / 2, (double) box) - box / 2;
	}
}

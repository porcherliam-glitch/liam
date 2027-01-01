package de.novaclient.fx;

import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Matrix4fc;

/** The place where the game calls the effects. A broken effect is switched off instead of crashing the game. */
public final class Fx {
	private static final WorldCanvas CANVAS = new WorldCanvas();
	private static ClientLevel level;
	private static boolean particlesBroken;
	private static int shapes;
	private static int triangles;
	private static long nanos;

	private Fx() {
	}

	/** Every tick, also without a world. */
	public static void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			Particles.clear();
			Combat.clear();
		}
		if (level != null && !client.isPaused()) {
			Particles.tick();
			Combat.tick(client);
		}
	}

	public static void beginWorld(Matrix4fc projection, Matrix4fc rotation) {
		SkyPainter.setCamera(projection, rotation);
	}

	/** Draws the glowing shapes of all modules; they are hidden by blocks in front of them. */
	public static void drawWorld(CameraRenderState camera) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) {
			return;
		}
		long start = System.nanoTime();
		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		CANVAS.begin(camera);
		for (Module module : Modules.all()) {
			if (module.isEnabled() && module instanceof WorldEffect effect) {
				guard(module, () -> effect.renderEffect(CANVAS, client, partialTick));
				CANVAS.throughWalls(false);
				CANVAS.endModel();
			}
		}
		if (!particlesBroken) {
			try {
				Particles.render(CANVAS, partialTick);
				shapes = CANVAS.count();
				triangles = CANVAS.triangles();
				// From here on the graphics card works.
				nanos = System.nanoTime() - start;
				CANVAS.finish(client.getMainRenderTarget());
			} catch (RuntimeException exception) {
				particlesBroken = true;
				failed("world effects", exception);
			}
		}
	}

	/** Returns true if the sky of the game must not be drawn. */
	public static boolean drawSky() {
		if (!Modules.SKY.isEnabled()) {
			return false;
		}
		guard(Modules.SKY, Modules.SKY::draw);
		return Modules.SKY.isEnabled();
	}

	/** Returns true if the silhouettes were drawn in the chosen style. */
	public static boolean drawSilhouettes(GpuTextureView mask, boolean visible) {
		if (!Modules.ESP.hasOwnStyle()) {
			return false;
		}
		if (visible) {
			guard(Modules.ESP, () -> Modules.ESP.drawSilhouettes(mask));
		}
		return true;
	}

	public static void drawHand() {
		Minecraft client = Minecraft.getInstance();
		if (Modules.HAND_GLOW.isEnabled() && client.options.getCameraType().isFirstPerson() && !client.options.hideGui) {
			guard(Modules.HAND_GLOW, Modules.HAND_GLOW::draw);
		}
	}

	/** After world and hand, before the HUD. */
	public static void drawScreen() {
		if (Modules.PICTURE.isEnabled()) {
			guard(Modules.PICTURE, Modules.PICTURE::draw);
		}
		if (Modules.MOTION_BLUR.isEnabled()) {
			guard(Modules.MOTION_BLUR, Modules.MOTION_BLUR::draw);
		}
	}

	public static void endFrame() {
		FxUniforms.endFrame();
	}

	/** Shapes drawn into the world in the last frame. */
	public static int shapes() {
		return shapes;
	}

	/** Triangles of the last frame. */
	public static int triangles() {
		return triangles;
	}

	/** Processor time for collecting the shapes of the last frame. */
	public static long nanos() {
		return nanos;
	}

	private static void guard(Module module, Runnable draw) {
		try {
			draw.run();
		} catch (RuntimeException exception) {
			failed(module.id(), exception);
			module.setEnabled(false);
		}
	}

	static void failed(String what, RuntimeException exception) {
		NovaClient.LOGGER.error("Effect {} failed, switching it off", what, exception);
	}
}

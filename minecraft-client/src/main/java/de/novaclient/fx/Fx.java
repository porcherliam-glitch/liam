package de.novaclient.fx;

import java.util.List;

import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.feature.world.GroundModule;
import de.novaclient.module.Module;
import de.novaclient.util.CostMeter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Matrix4fc;

/** The place where the game calls the effects. A broken effect is switched off instead of crashing the game. */
public final class Fx {
	private static final WorldCanvas CANVAS = new WorldCanvas();
	private static final WorldCanvas HAND = new WorldCanvas();
	private static final List<GroundModule> GROUND = List.of(Modules.WORLD_COLOR, Modules.WET_GROUND, Modules.SNOW_GROUND, Modules.DARK_GROUND);
	private static boolean groundDrawn;
	private static boolean heldBroken;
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
		HeldItems.beginWorld();
		groundDrawn = false;
	}

	/** After the blocks and before creatures, which must not get snow on their heads. */
	public static void afterTerrain() {
		if (groundDrawn) {
			return;
		}
		groundDrawn = true;
		for (GroundModule module : GROUND) {
			if (module.isEnabled()) {
				guard(module, module::draw);
			}
		}
	}

	public static void beforeWater() {
		if (Modules.REALISTIC_WATER.isEnabled()) {
			guard(Modules.REALISTIC_WATER, GroundPainter::beforeWater);
		}
	}

	public static void afterWater() {
		if (Modules.REALISTIC_WATER.isEnabled() && !Minecraft.useShaderTransparency()) {
			guard(Modules.REALISTIC_WATER, Modules.REALISTIC_WATER::draw);
		}
	}

	/** Draws the glowing shapes of all modules; they are hidden by blocks in front of them. */
	public static void drawWorld(CameraRenderState camera) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) {
			return;
		}
		if (Modules.SHADER_LIGHT.isEnabled()) {
			guard(Modules.SHADER_LIGHT, Modules.SHADER_LIGHT::draw);
		}
		long start = System.nanoTime();
		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		CANVAS.begin(camera);
		for (Module module : Modules.effects()) {
			if (module instanceof WorldEffect effect && (module.isEnabled() || effect.drawsWhileOff())) {
				guard(module, () -> effect.renderEffect(CANVAS, client, partialTick));
				CANVAS.throughWalls(false);
				CANVAS.endModel();
			}
		}
		if (!particlesBroken) {
			try {
				HeldItems.draw(CANVAS);
				HeldItems.end();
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
		if (Modules.SHADER_LIGHT.blursDistance()) {
			guard(Modules.SHADER_LIGHT, Modules.SHADER_LIGHT::drawFocus);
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

	/** Our own models in the hands of the player, in the same step in which the game draws the hands. */
	public static void drawHeldItems() {
		if (!heldBroken) {
			try {
				HAND.beginScreen();
				HeldItems.draw(HAND);
				if (Modules.FLAME_HANDS.isEnabled()) {
					Modules.FLAME_HANDS.draw(HAND);
				}
				if (Modules.WEAPON_TRAIL.isEnabled()) {
					Modules.WEAPON_TRAIL.draw(HAND, HeldItems.cuts());
				}
				HAND.finish(Minecraft.getInstance().getMainRenderTarget());
			} catch (RuntimeException exception) {
				heldBroken = true;
				failed("items in hands", exception);
			}
		}
		HeldItems.end();
	}

	public static void drawHand() {
		Minecraft client = Minecraft.getInstance();
		if (Modules.ECHO_HAND.isEnabled() && client.options.getCameraType().isFirstPerson() && !client.options.hideGui) {
			guard(Modules.ECHO_HAND, Modules.ECHO_HAND::draw);
		}
		if (Modules.HAND_GLOW.isEnabled() && client.options.getCameraType().isFirstPerson() && !client.options.hideGui) {
			guard(Modules.HAND_GLOW, Modules.HAND_GLOW::draw);
		}
	}

	/** After world and hand, before the HUD. */
	public static void drawScreen() {
		if (Modules.HIT_IMPACT.isEnabled() && Modules.HIT_IMPACT.isActive()) {
			guard(Modules.HIT_IMPACT, Modules.HIT_IMPACT::draw);
		}
		if (Modules.PICTURE.isEnabled()) {
			guard(Modules.PICTURE, Modules.PICTURE::draw);
		}
		if (Modules.MOTION_BLUR.isEnabled()) {
			guard(Modules.MOTION_BLUR, Modules.MOTION_BLUR::draw);
		}
	}

	public static void endFrame() {
		CostMeter.endFrame();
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
		long start = System.nanoTime();
		try {
			draw.run();
			CostMeter.draw(module, System.nanoTime() - start);
		} catch (RuntimeException exception) {
			failed(module.id(), exception);
			module.setEnabled(false);
		}
	}

	static void failed(String what, RuntimeException exception) {
		NovaClient.LOGGER.error("Effect {} failed, switching it off", what, exception);
	}
}

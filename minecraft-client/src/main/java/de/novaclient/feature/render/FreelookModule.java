package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Look around your character while the key is held, without turning it. */
public final class FreelookModule extends Module {
	private final ModeSetting view = mode("view", "Ansicht", "Von hinten", "Von vorne", "Aus den Augen");
	private final BoolSetting invert = bool("invert", "Hoch und runter vertauschen", false);
	private final NumberSetting speed = number("speed", "Maus-Tempo (%)", 100, 20, 200, 10);
	private final BoolSetting toggle = bool("toggle", "Taste nur antippen statt halten", false);
	private final NumberSetting distance = number("distance", "Abstand der Kamera", 4, 1, 16, 0.5);
	private final BoolSetting wheel = bool("wheel", "Mausrad ändert den Abstand", true);
	private final BoolSetting back = bool("back", "Danach weich zurückdrehen", true);
	private final Anim far = new Anim(4);
	private float wheelAway;
	private float returning;
	private boolean wasHeld;
	private boolean looking;
	private float yaw;
	private float pitch;
	private CameraType previousView;

	public FreelookModule() {
		super("freelook", "Freelook", Category.RENDER, "Taste halten und umschauen, ohne deine Figur zu drehen. Das Mausrad ändert den Abstand.");
		defaults(true, GLFW.GLFW_KEY_LEFT_ALT);
	}

	@Override
	public boolean worksWhileHeld() {
		return true;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		boolean held = isKeyHeld(client);
		boolean wanted = toggle.on() ? held && !wasHeld ? !looking : looking && isEnabled() : held;
		wasHeld = held;
		if (wanted && !looking) {
			yaw = client.player.getYRot();
			pitch = client.player.getXRot();
			previousView = client.options.getCameraType();
			wheelAway = 0;
			far.set(previousView.isFirstPerson() ? 0.6F : 4);
			client.options.setCameraType(switch (view.index()) {
				case 1 -> CameraType.THIRD_PERSON_FRONT;
				case 2 -> CameraType.FIRST_PERSON;
				default -> CameraType.THIRD_PERSON_BACK;
			});
		} else if (!wanted && looking) {
			if (back.on() && client.player != null && returning < 1) {
				// A few ticks of turning back before the old view returns
				returning += 0.34F;
				yaw = Mth.rotLerp(0.55F, yaw, client.player.getYRot());
				pitch = Mth.lerp(0.55F, pitch, client.player.getXRot());
				return;
			}
			client.options.setCameraType(previousView);
		}
		returning = 0;
		looking = wanted;
	}

	public boolean looking() {
		return looking;
	}

	/** Called by the mouse mixin. Returns true if the wheel was used. */
	public boolean onScroll(double amount) {
		if (!looking || !wheel.on() || amount == 0) {
			return false;
		}
		wheelAway = (float) Mth.clamp(wheelAway - amount * 0.6, 1 - distance.get(), 24);
		return true;
	}

	/** How far the camera is away, gliding. */
	public float distance() {
		return far.glide(Math.max(1, distance.asFloat() + wheelAway), 12);
	}

	/** Mouse movement in the units of {@code Entity.turn}. */
	public void turn(double x, double y) {
		float step = 0.15F * speed.asFloat() / 100;
		yaw += (float) x * step;
		pitch = Math.max(-90.0F, Math.min(90.0F, pitch + (float) y * (invert.on() ? -step : step)));
	}

	public float yaw() {
		return yaw;
	}

	public float pitch() {
		return pitch;
	}
}

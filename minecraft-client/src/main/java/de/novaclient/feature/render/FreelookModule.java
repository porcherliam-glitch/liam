package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Look around your character while the key is held, without turning it. */
public final class FreelookModule extends Module {
	private final ModeSetting view = mode("view", "Ansicht", "Von hinten", "Von vorne", "Aus den Augen");
	private final BoolSetting invert = bool("invert", "Hoch und runter vertauschen", false);
	private final NumberSetting speed = number("speed", "Maus-Tempo (%)", 100, 20, 200, 10);
	private final BoolSetting toggle = bool("toggle", "Taste nur antippen statt halten", false);
	private boolean wasHeld;
	private boolean looking;
	private float yaw;
	private float pitch;
	private CameraType previousView;

	public FreelookModule() {
		super("freelook", "Freelook", Category.RENDER, "Taste halten und umschauen, ohne deine Figur zu drehen.");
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
			client.options.setCameraType(switch (view.index()) {
				case 1 -> CameraType.THIRD_PERSON_FRONT;
				case 2 -> CameraType.FIRST_PERSON;
				default -> CameraType.THIRD_PERSON_BACK;
			});
		} else if (!wanted && looking) {
			client.options.setCameraType(previousView);
		}
		looking = wanted;
	}

	public boolean looking() {
		return looking;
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

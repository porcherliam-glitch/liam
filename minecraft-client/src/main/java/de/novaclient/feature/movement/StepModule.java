package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class StepModule extends Module {
	private static final double NORMAL = 0.6;

	private final NumberSetting height = number("height", "Höhe", 1.0, 1.0, 5, 0.5);
	private final BoolSetting sneaking = bool("sneaking", "Nicht beim Schleichen", true);
	private final BoolSetting jumping = bool("jumping", "Nur solange du die Leertaste hältst", false);
	private final BoolSetting sprinting = bool("sprinting", "Nur beim Sprinten", false);

	public StepModule() {
		super("step", "Step", Category.MOVEMENT, "Läuft Blöcke hoch, ohne zu springen.");
	}

	@Override
	public void onTick(Minecraft client) {
		set(client, sneaking.on() && client.player.isShiftKeyDown() || jumping.on() && !client.options.keyJump.isDown() || sprinting.on() && !client.player.isSprinting() ? NORMAL : height.get());
	}

	@Override
	protected void onDisable(Minecraft client) {
		set(client, NORMAL);
	}

	private static void set(Minecraft client, double value) {
		if (client.player == null) {
			return;
		}
		AttributeInstance step = client.player.getAttribute(Attributes.STEP_HEIGHT);
		if (step != null) {
			step.setBaseValue(value);
		}
	}
}

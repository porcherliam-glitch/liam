package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class StepModule extends Module {
	private static final double NORMAL = 0.6;

	private final NumberSetting height = number("height", "Höhe", 1.0, 1.0, 5, 0.5);
	private final BoolSetting sneaking = bool("sneaking", "Nicht beim Schleichen", true);
	private final BoolSetting jumping = bool("jumping", "Nur solange du die Leertaste hältst", false);
	private final BoolSetting down = bool("down", "Auch schnell hinunter", false);
	private final NumberSetting deep = number("deep", "Hinunter bis (Blöcke)", 1, 1, 5, 0.5);
	private boolean stood;
	private final BoolSetting sprinting = bool("sprinting", "Nur beim Sprinten", false);

	public StepModule() {
		super("step", "Step", Category.MOVEMENT, "Läuft Blöcke hoch, ohne zu springen, und auf Wunsch genauso schnell wieder hinunter.");
		deep.showIf(down::on);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		// Just walked off an edge, and there is ground soon below
		if (down.on() && stood && !player.onGround() && player.getDeltaMovement().y <= 0 && !player.isInWater() && !player.onClimbable() && !player.isShiftKeyDown()
				&& !client.level.noCollision(player, player.getBoundingBox().expandTowards(0, -deep.get() - 0.1, 0))) {
			player.setDeltaMovement(player.getDeltaMovement().x, -1.2, player.getDeltaMovement().z);
		}
		stood = player.onGround();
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

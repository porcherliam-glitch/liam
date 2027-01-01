package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class AutoSprintModule extends Module {
	private final BoolSetting using = bool("using", "Nicht beim Essen und Bogenspannen", false);
	private final BoolSetting sneak = bool("sneak", "Nicht beim Schleichen", true);
	private final BoolSetting hunger = bool("hunger", "Aufhören bei wenig Hunger", false);
	private final NumberSetting least = number("least", "Ab Hunger", 10, 7, 20, 1);

	public AutoSprintModule() {
		super("auto_sprint", "Auto Sprint", Category.MOVEMENT, "Du sprintest immer, ohne Taste.");
		least.showIf(hunger::on);
	}

	@Override
	public void onTick(Minecraft client) {
		// With the vanilla "toggle sprint" setting a key press would flip it every tick.
		if (!client.options.toggleSprint().get()) {
			client.options.keySprint.setDown(!(using.on() && client.player.isUsingItem() || sneak.on() && client.player.isShiftKeyDown()
					|| hunger.on() && client.player.getFoodData().getFoodLevel() < least.asInt()));
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.options != null && !client.options.toggleSprint().get()) {
			client.options.keySprint.setDown(false);
		}
	}
}

package de.novaclient.feature.movement;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class AutoSprintModule extends Module {
	private final BoolSetting omni = bool("omni", "In alle Richtungen (auch seitlich und rückwärts)", false);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting using = bool("using", "Nicht beim Essen und Bogenspannen", false);
	private final BoolSetting sneak = bool("sneak", "Nicht beim Schleichen", true);
	private final BoolSetting hunger = bool("hunger", "Aufhören bei wenig Hunger", false);
	private final NumberSetting least = number("least", "Ab Hunger", 10, 7, 20, 1);

	public AutoSprintModule() {
		super("auto_sprint", "Auto Sprint", Category.MOVEMENT, "Du sprintest immer, ohne Taste, auf Wunsch in alle Richtungen oder nur im Kampf.");
		least.showIf(hunger::on);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean wanted = !(using.on() && player.isUsingItem() || sneak.on() && player.isShiftKeyDown() || hunger.on() && player.getFoodData().getFoodLevel() < least.asInt() || fight.on() && Combat.target() == null);
		// With the vanilla "toggle sprint" setting a key press would flip it every tick.
		if (!client.options.toggleSprint().get()) {
			client.options.keySprint.setDown(wanted);
		}
		if (omni.on() && wanted && player.input.getMoveVector().lengthSquared() > 0 && !player.isSprinting() && player.getFoodData().getFoodLevel() > 6 && !player.isInWater()) {
			player.setSprinting(true);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.options != null && !client.options.toggleSprint().get()) {
			client.options.keySprint.setDown(false);
		}
	}
}
